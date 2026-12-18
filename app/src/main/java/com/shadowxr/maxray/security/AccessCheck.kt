package com.shadowxr.maxray.security

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build

import java.net.HttpURLConnection
import java.net.Proxy
import java.net.ProxySelector
import java.net.URI
import java.net.URL

import org.json.JSONObject

sealed class CheckResult {

    data object Allowed : CheckResult()

    data class Blocked(
        val reason: String
    ) : CheckResult()
}

class AccessCheck(
    private val context: Context,
    private val allowedCountries: Set<String>
) {

    fun run(): CheckResult {

        // 1. Проверка VPN

        if (isVpnActive()) {
            return CheckResult.Blocked(
                "Обнаружено VPN-подключение. " +
                "Отключите VPN и повторите проверку."
            )
        }

        // 2. Проверка прокси

        if (isProxyActive()) {
            return CheckResult.Blocked(
                "Обнаружен системный прокси. " +
                "Отключите прокси и повторите проверку."
            )
        }

        // 3. Проверка IP-региона

        val country = try {
            getCountryByIp()
        } catch (_: Exception) {
            return CheckResult.Blocked(
                "Не удалось определить регион IP. " +
                "Проверьте интернет-соединение."
            )
        }

        // 4. Проверка разрешённой страны

        if (country !in allowedCountries) {
            return CheckResult.Blocked(
                "Регион IP ($country) не разрешён."
            )
        }

        return CheckResult.Allowed
    }

    private fun isVpnActive(): Boolean {

        val manager =
            context.getSystemService(
                Context.CONNECTIVITY_SERVICE
            ) as ConnectivityManager

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            manager.allNetworks.any { network ->

                manager.getNetworkCapabilities(network)
                    ?.hasTransport(
                        NetworkCapabilities.TRANSPORT_VPN
                    ) == true
            }

        } else {

            @Suppress("DEPRECATION")
            manager.activeNetworkInfo?.type == 17
        }
    }

    private fun isProxyActive(): Boolean {

        val host =
            System.getProperty("http.proxyHost")
                ?: System.getProperty("https.proxyHost")

        if (
            !host.isNullOrBlank() &&
            host !in setOf("localhost", "127.0.0.1")
        ) {
            return true
        }

        return try {

            ProxySelector.getDefault()
                ?.select(URI("https://web.max.ru/"))
                .orEmpty()
                .any {
                    it.type() != Proxy.Type.DIRECT
                }

        } catch (_: Exception) {
            false
        }
    }

    private fun getCountryByIp(): String {

        val connection =
            URL("https://ipwho.is/")
                .openConnection() as HttpURLConnection

        connection.connectTimeout = 6000
        connection.readTimeout = 6000
        connection.requestMethod = "GET"

        try {

            val response = JSONObject(
                connection.inputStream
                    .bufferedReader()
                    .use { it.readText() }
            )

            if (!response.optBoolean("success", false)) {
                error("IP lookup failed")
            }

            return response
                .getString("country_code")
                .uppercase()

        } finally {
            connection.disconnect()
        }
    }
}

object RegionConfig {

    // Список разрешённых стран MaxRay.
    // ISO 3166-1 alpha-2.

    val ALLOWED_COUNTRIES = setOf(

        "RU", // Россия
        "KZ", // Казахстан
        "BY", // Беларусь
        "AZ", // Азербайджан
        "AM", // Армения
        "GE", // Грузия
        "KG", // Кыргызстан
        "MD", // Молдова
        "TJ", // Таджикистан
        "TM", // Туркменистан
        "UZ", // Узбекистан

        "CN", // Китай
        "IN", // Индия
        "ID", // Индонезия
        "MY", // Малайзия
        "TH", // Таиланд
        "VN", // Вьетнам
        "LA", // Лаос
        "KH", // Камбоджа
        "MM", // Мьянма
        "PK", // Пакистан
        "AF", // Афганистан
        "PW", // Палау

        "TR", // Турция
        "AE", // ОАЭ
        "SA", // Саудовская Аравия
        "QA", // Катар
        "KW", // Кувейт
        "IQ", // Ирак
        "LB", // Ливан
        "EG", // Египет

        "ZA", // ЮАР
        "TZ", // Танзания
        "GM", // Гамбия
        "CD", // ДР Конго
        "CG", // Республика Конго

        "BR", // Бразилия
        "CU", // Куба
        "VE", // Венесуэла
        "CO", // Колумбия
        "BO", // Боливия
        "NI", // Никарагуа
        "GD", // Гренада
        "KN"  // Сент-Китс и Невис
    )
}