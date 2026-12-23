package com.example.auto

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.MessageTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator

/**
 * Separate Android Auto Car App Library service strictly following Google's
 * automotive template & driver distraction guidelines (no video playback,
 * no phone-screen mirroring, large accessible templated controls).
 */
class BydCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        } else {
            HostValidator.Builder(applicationContext)
                .addAllowedHosts(androidx.car.app.R.array.hosts_allowlist_sample)
                .build()
        }
    }

    override fun onCreateSession(): Session = BydCarSession()
}

class BydCarSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return BydCarHomeScreen(carContext)
    }
}

class BydCarHomeScreen(carContext: CarContext) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        val listBuilder = ItemList.Builder()
            .addItem(
                Row.Builder()
                    .setTitle("BYD AI Asistan (Sesli)")
                    .addText("Türkçe sesli komut ve güvenli sürüş yanıtları")
                    .setOnClickListener {
                        screenManager.push(BydCarInfoScreen(carContext, "BYD AI Asistan", "Sesli komutlar telefon veya mikrofon üzerinden çalıştırılır. Araç hareket hâlindeyken yalnızca kısa sesli yanıtlar verilir."))
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Yakındaki Şarj İstasyonları")
                    .addText("Google Maps üzerinden hızlı rota aç")
                    .setOnClickListener {
                        launchCarNavQuery("şarj istasyonu")
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Yakındaki Benzin İstasyonları")
                    .addText("DM-i hibrit yakıt noktaları")
                    .setOnClickListener {
                        launchCarNavQuery("benzin istasyonu")
                    }
                    .build()
            )
            .addItem(
                Row.Builder()
                    .setTitle("Drive Media (Radyo)")
                    .addText("Sürüşte yalnızca güvenli ses yayını")
                    .setOnClickListener {
                        screenManager.push(BydCarInfoScreen(carContext, "Drive Media Güvenli Ses", "Canlı TV ve YouTube video görüntüleri sürüş güvenliği nedeniyle Android Auto'da kapalıdır. Radyo ve medya kontrolleri telefon uygulamasındaki Media3 oturumundan yönetilir."))
                    }
                    .build()
            )

        return ListTemplate.Builder()
            .setSingleList(listBuilder.build())
            .setTitle("BYD Smart Cockpit")
            .setHeaderAction(Action.APP_ICON)
            .build()
    }

    private fun launchCarNavQuery(query: String) {
        val intent = Intent(CarContext.ACTION_NAVIGATE, Uri.parse("geo:0,0?q=$query"))
        runCatching { carContext.startCarApp(intent) }.onFailure {
            screenManager.push(BydCarInfoScreen(carContext, "Navigasyon", "Araçta uygun navigasyon uygulaması bulunamadı."))
        }
    }
}

class BydCarInfoScreen(
    carContext: CarContext,
    private val title: String,
    private val message: String
) : Screen(carContext) {
    override fun onGetTemplate(): Template {
        return MessageTemplate.Builder(message)
            .setTitle(title)
            .setHeaderAction(Action.BACK)
            .addAction(
                Action.Builder()
                    .setTitle("Tamam")
                    .setOnClickListener { screenManager.pop() }
                    .build()
            )
            .build()
    }
}
