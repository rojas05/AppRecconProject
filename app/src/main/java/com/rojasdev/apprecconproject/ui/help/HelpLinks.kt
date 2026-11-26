package com.rojasdev.apprecconproject.ui.help

import java.net.URLEncoder

const val SUPPORT_PHONE = "573170157414"
const val PLAY_STORE_WHATSAPP = "https://play.google.com/store/search?q=whatsapp&c=apps&hl=es_419&gl=US"
const val FACEBOOK_URL = "https://www.facebook.com/profile.php?id=61550862172662"
const val WEBSITE_URL = "https://reccon-web.vercel.app/"
const val TIKTOK_URL = "https://www.tiktok.com/@reccon242"
const val SUPPORT_AD_UNIT = "ca-app-pub-6507674390958957/4557504758"

/** Legacy `whatsapp://send` URI (same scheme as the legacy help); the text is URL-encoded, which the legacy one was not. */
fun whatsAppUri(phone: String, message: String): String =
    "whatsapp://send?phone=$phone&text=" + URLEncoder.encode(message, "UTF-8").replace("+", "%20")
