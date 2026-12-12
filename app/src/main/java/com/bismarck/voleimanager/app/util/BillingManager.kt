package com.bismarck.voleimanager.app.util

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Fachada sobre o Google Play Billing Library — busca as ofertas de assinatura cadastradas no
 * Play Console, lança o fluxo de compra nativo da Play Store e reconhece (`acknowledge`) compras
 * concluídas (obrigatório em até 3 dias, senão a Play Store estorna automaticamente).
 *
 * O que é refletido aqui ([activeProductIds]) é só o conhecimento **local e otimista** da última
 * compra vista no aparelho (via `queryPurchasesAsync`/`PurchasesUpdatedListener`) — a fonte de
 * verdade definitiva da assinatura (renovação, cancelamento, período de graça, reembolso) precisa
 * ser validada no backend por Real-time Developer Notifications (`purchase-validation-function`,
 * ainda não implementada em `volei_manager_backend`) e refletida em `users/{uid}.activeEntitlement`
 * no Firestore. Até essa fase existir, [VoleiViewModel] usa este estado local como um substituto
 * best-effort, do mesmo jeito que [CloudFunctionsManager.switchPremiumGroup] já é "melhor esforço"
 * enquanto não há assinatura validada no servidor.
 */
object BillingManager : com.bismarck.voleimanager.app.platform.BillingService {
    private const val TAG = "BillingManager"

    private var billingClient: BillingClient? = null
    private var productDetailsCache: Map<String, ProductDetails> = emptyMap()

    private val _offers = MutableStateFlow<List<SubscriptionOffer>>(emptyList())
    override val offers: StateFlow<List<SubscriptionOffer>> = _offers.asStateFlow()

    /** IDs de produto (ex.: [BillingProductIds.SINGLE_GROUP], [BillingProductIds.LIFETIME]) com
     *  uma compra ativa reconhecida localmente. Vazio enquanto não há nenhuma compra conhecida.
     *  Assinaturas e compras únicas são consultadas separadamente e somadas aqui. */
    private val _activeProductIds = MutableStateFlow<Set<String>>(emptySet())
    override val activeProductIds: StateFlow<Set<String>> = _activeProductIds.asStateFlow()
    private var activeSubscriptionIds: Set<String> = emptySet()
    private var activeOneTimeIds: Set<String> = emptySet()
    private var subscriptionOffers: List<SubscriptionOffer> = emptyList()
    private var oneTimeOffers: List<SubscriptionOffer> = emptyList()

    /** Ver [AcknowledgedPurchase]. Buffer pequeno só para não perder um evento emitido antes do
     *  ViewModel terminar de se inscrever (init roda [init] e a coleta quase na mesma linha). */
    private val _purchaseEvents = MutableSharedFlow<AcknowledgedPurchase>(extraBufferCapacity = 4)
    override val purchaseEvents: SharedFlow<AcknowledgedPurchase> = _purchaseEvents.asSharedFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK ->
                purchases?.forEach(::handlePurchase)
            BillingClient.BillingResponseCode.USER_CANCELED ->
                Log.d(TAG, "Usuário cancelou o fluxo de compra.")
            else ->
                Log.d(TAG, "Compra não concluída: ${billingResult.debugMessage}")
        }
    }

    /** Deve ser chamado uma vez na inicialização do app (feito em `VoleiViewModel`, mesmo padrão de
     *  [AuthManager.init]/[TelemetryManager.init]). Nunca conecta de verdade em testes unitários. */
    fun init(context: Context) {
        if (isRunningInUnitTest || billingClient != null) return
        val client = BillingClient.newBuilder(context.applicationContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            // PBL 8.0.0+: deixa a própria biblioteca reconectar ao serviço da Play Store quando
            // uma chamada é feita com a conexão caída, em vez de exigir startConnection() manual
            // a cada onBillingServiceDisconnected.
            .enableAutoServiceReconnection()
            .build()
        billingClient = client
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: com.android.billingclient.api.BillingResult) {
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryOffers()
                    refreshPurchases()
                } else {
                    Log.d(TAG, "Falha ao conectar ao Play Billing: ${billingResult.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d(TAG, "Play Billing desconectado — tentará reconectar na próxima operação.")
            }
        })
    }

    private fun queryOffers() {
        querySubscriptionOffers()
        queryLifetimeOffer()
    }

    /** Busca o produto de compra única "Apoiador vitalício" e o expõe como uma oferta a mais em
     *  [offers] (sem período e sem teste grátis), para a tela Premium reaproveitar o mesmo fluxo. */
    private fun queryLifetimeOffer() {
        val client = billingClient ?: return
        val product = QueryProductDetailsParams.Product.newBuilder()
            .setProductId(BillingProductIds.LIFETIME)
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
        client.queryProductDetailsAsync(params) { billingResult, result ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, "queryProductDetails (vitalício) falhou: ${billingResult.debugMessage}")
                return@queryProductDetailsAsync
            }
            val details = result.productDetailsList.firstOrNull() ?: run {
                // Esperado até o produto in-app existir (e estar ativo) no Play Console.
                Log.d(TAG, "Produto vitalício não encontrado: ${result.unfetchedProductList}")
                return@queryProductDetailsAsync
            }
            productDetailsCache = productDetailsCache + (details.productId to details)
            val option = details.oneTimePurchaseOfferDetailsList?.firstOrNull()
            oneTimeOffers = option?.let {
                listOf(
                    SubscriptionOffer(
                        productId = details.productId,
                        basePlanId = BillingProductIds.BASE_PLAN_LIFETIME,
                        offerToken = it.offerToken.orEmpty(),
                        formattedPrice = it.formattedPrice,
                        billingPeriodIso = "",
                        priceAmountMicros = it.priceAmountMicros,
                        priceCurrencyCode = it.priceCurrencyCode
                    )
                )
            }.orEmpty()
            _offers.value = subscriptionOffers + oneTimeOffers
        }
    }

    private fun querySubscriptionOffers() {
        val client = billingClient ?: return
        val products = listOf(BillingProductIds.SINGLE_GROUP, BillingProductIds.MULTI_GROUP).map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        // PBL 8.0.0 mudou a assinatura do listener: o segundo parâmetro agora é um
        // QueryProductDetailsResult (com productDetailsList + unfetchedProductList), não mais a
        // List<ProductDetails> direta.
        client.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                // Esperado até os produtos existirem no Play Console (ver plano de implementação).
                Log.d(TAG, "queryProductDetails falhou: ${billingResult.debugMessage}")
                return@queryProductDetailsAsync
            }
            val detailsList = queryProductDetailsResult.productDetailsList
            if (queryProductDetailsResult.unfetchedProductList.isNotEmpty()) {
                // Esperado até todos os produtos/planos existirem no Play Console.
                Log.d(TAG, "Produtos não encontrados: ${queryProductDetailsResult.unfetchedProductList}")
            }
            productDetailsCache = productDetailsCache + detailsList.associateBy { it.productId }
            subscriptionOffers = detailsList.flatMap { details ->
                details.subscriptionOfferDetails.orEmpty().mapNotNull { offer ->
                    // Uma oferta com teste grátis tem duas fases: a grátis (preço 0) e a
                    // recorrente. O preço mostrado é sempre o da fase recorrente (a última).
                    val phases = offer.pricingPhases.pricingPhaseList
                    val pricingPhase = phases.lastOrNull() ?: return@mapNotNull null
                    val trialPhase = phases.dropLast(1).firstOrNull { it.priceAmountMicros == 0L }
                    SubscriptionOffer(
                        productId = details.productId,
                        basePlanId = offer.basePlanId,
                        offerToken = offer.offerToken,
                        formattedPrice = pricingPhase.formattedPrice,
                        billingPeriodIso = pricingPhase.billingPeriod,
                        priceAmountMicros = pricingPhase.priceAmountMicros,
                        priceCurrencyCode = pricingPhase.priceCurrencyCode,
                        offerId = offer.offerId,
                        freeTrialDays = trialPhase?.let { isoPeriodDays(it.billingPeriod) * it.billingCycleCount.coerceAtLeast(1) } ?: 0
                    )
                }
            }
            _offers.value = subscriptionOffers + oneTimeOffers
        }
    }

    /** Lança o fluxo de compra nativo da Play Store para [offer]. Retorna `false` se o billing
     *  ainda não está pronto (ex.: sem conexão, produtos não carregados) — quem chama deve tratar
     *  isso mostrando uma mensagem amigável em vez de travar. */
    fun launchPurchaseFlow(activity: Activity, offer: SubscriptionOffer): Boolean {
        val client = billingClient ?: return false
        val productDetails = productDetailsCache[offer.productId] ?: return false
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .apply { if (offer.offerToken.isNotEmpty()) setOfferToken(offer.offerToken) }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        val result = client.launchBillingFlow(activity, flowParams)
        return result.responseCode == BillingClient.BillingResponseCode.OK
    }

    /** Reconsulta as assinaturas ativas conhecidas pela Play Store neste aparelho/conta (ex.: ao
     *  reabrir o app), atualizando [activeProductIds] e reconhecendo qualquer compra pendente. */
    override fun refreshPurchases() {
        val client = billingClient ?: return
        listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP).forEach { type ->
            val params = QueryPurchasesParams.newBuilder().setProductType(type).build()
            client.queryPurchasesAsync(params) { billingResult, purchases ->
                if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                    Log.d(TAG, "queryPurchasesAsync ($type) falhou: ${billingResult.debugMessage}")
                    return@queryPurchasesAsync
                }
                val active = purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val ids = active.flatMap { it.products }.toSet()
                // Cada tipo substitui só a sua parte: assinatura expirada some, vitalício
                // reembolsado também (a Play deixa de devolvê-lo), sem um apagar o outro.
                if (type == BillingClient.ProductType.SUBS) activeSubscriptionIds = ids else activeOneTimeIds = ids
                _activeProductIds.value = activeSubscriptionIds + activeOneTimeIds
                active.forEach(::handlePurchase)
            }
        }
    }

    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        _activeProductIds.value = _activeProductIds.value + purchase.products
        purchase.products.firstOrNull()?.let { productId ->
            _purchaseEvents.tryEmit(AcknowledgedPurchase(purchase.purchaseToken, productId, isNew = !purchase.isAcknowledged))
        }
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(ackParams) { billingResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.d(TAG, "acknowledgePurchase falhou: ${billingResult.debugMessage}")
            }
        }
    }
}
