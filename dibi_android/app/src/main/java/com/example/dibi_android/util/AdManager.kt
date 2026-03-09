package com.example.dibi_android.util

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback

/**
 * 💰 AD MANAGER - Gestion des publicités AdMob
 * 
 * Responsabilités :
 * - Initialiser AdMob
 * - Charger et afficher les bannières
 * - Charger et afficher les interstitiels
 * - Respecter le statut premium (pas de pub si premium)
 */
class AdManager(
    private val context: Context,
    private val isPremium: Boolean
) {
    
    companion object {
        // IDs de test AdMob - À remplacer par les vrais IDs en production
        private const val BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    }

    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false

    init {
        if (!isPremium) {
            initializeAdMob()
            loadInterstitial()
        }
    }

    /**
     * Initialise le SDK AdMob
     */
    private fun initializeAdMob() {
        MobileAds.initialize(context) { initializationStatus ->
            println("✅ AdMob initialisé : ${initializationStatus.adapterStatusMap}")
        }
    }

    /**
     * Charge une bannière publicitaire
     */
    fun loadBanner(adView: AdView) {
        if (isPremium) {
            adView.visibility = android.view.View.GONE
            return
        }

        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }

    /**
     * Charge un interstitiel en arrière-plan
     */
    private fun loadInterstitial() {
        if (isPremium || isInterstitialLoading) return

        isInterstitialLoading = true

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context,
            INTERSTITIAL_AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isInterstitialLoading = false
                    println("✅ Interstitiel chargé")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isInterstitialLoading = false
                    println("❌ Erreur chargement interstitiel : ${error.message}")
                }
            }
        )
    }

    /**
     * Affiche un interstitiel (si disponible et non premium)
     */
    fun showInterstitial() {
        if (isPremium) return

        if (interstitialAd != null && context is Activity) {
            interstitialAd?.show(context)
            
            // Recharger un nouvel interstitiel pour la prochaine fois
            interstitialAd = null
            loadInterstitial()
        } else {
            println("⚠️ Interstitiel pas encore chargé")
            loadInterstitial()
        }
    }

    /**
     * Vérifie si un interstitiel est prêt
     */
    fun isInterstitialReady(): Boolean {
        return !isPremium && interstitialAd != null
    }
}
