package app.professor.khatm.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec

/** A post from the app's admin to every user. */
data class Post(val id: String, val time: Long, val title: String, val body: String, val link: String = "")

/**
 * Posts travel through ntfy.sh (a free public push service): every phone keeps a live connection to
 * the topic, so a post reaches everyone within a second or two. Each post is signed with the admin's
 * private key and checked here with the public key, so nobody else can send posts to users.
 */
object Posts {
    const val SERVER = "https://ntfy.sh"
    const val TOPIC = "khatmiasan-bc3bca99f72fd9b70ae90822"
    private const val PUBLIC_KEY =
        "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEpHGpvsqLPeraNVMlqIB59qvHr5MkI4xk7s0WqI+nZwl6KGXcqnUMpK/vw4u9E3cPYs6UpPzSasVbZC6xjE2FSA=="

    private fun payload(title: String, body: String, ts: Long, link: String = "") =
        (if (link.isEmpty()) "$ts\n$title\n$body" else "$ts\n$title\n$body\n$link").toByteArray(Charsets.UTF_8)

    private val publicKey by lazy {
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.decode(PUBLIC_KEY, Base64.DEFAULT)))
    }

    /** Parses and verifies a message from the topic; null if it is not a genuine admin post. */
    fun parse(id: String, message: String): Post? = try {
        val o = JSONObject(message)
        val title = o.optString("t"); val body = o.optString("b"); val ts = o.getLong("ts"); val link = o.optString("l")
        val sig = Base64.decode(o.getString("s"), Base64.DEFAULT)
        val v = Signature.getInstance("SHA256withECDSA").apply { initVerify(publicKey); update(payload(title, body, ts, link)) }
        if (v.verify(sig) && (body.isNotBlank() || link.isNotBlank())) Post(id, ts, title, body, link) else null
    } catch (_: Exception) { null }

    /** True if [key] is the admin's private key (it can sign posts the app accepts). */
    fun isValidAdminKey(key: String): Boolean = try {
        val k = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(Base64.decode(key.trim(), Base64.DEFAULT)))
        val sig = Signature.getInstance("SHA256withECDSA").apply { initSign(k); update("test".toByteArray()) }.sign()
        Signature.getInstance("SHA256withECDSA").apply { initVerify(publicKey); update("test".toByteArray()) }.verify(sig)
    } catch (_: Exception) { false }

    // only the SHA-256 of the sender's password is stored, never the password itself
    private const val PIN_HASH = "ff3eb20a3f80b3d23c59c1e336d1f7272348840f8da3875b87039fd5ad52179f"
    fun checkPin(pin: String): Boolean {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest("post-pin:${pin.trim()}".toByteArray())
        return d.joinToString("") { "%02x".format(it) } == PIN_HASH
    }

    val isAdmin get() = Prefs.adminKey.isNotEmpty()

    /** Signs and sends a post to everyone. Call from a background thread; throws on failure. */
    fun send(title: String, body: String, link: String = "") {
        val k = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(Base64.decode(Prefs.adminKey, Base64.DEFAULT)))
        val ts = System.currentTimeMillis()
        val sig = Signature.getInstance("SHA256withECDSA").apply { initSign(k); update(payload(title, body, ts, link)) }.sign()
        val msg = JSONObject().put("t", title).put("b", body).put("ts", ts).put("s", Base64.encodeToString(sig, Base64.NO_WRAP))
            .apply { if (link.isNotEmpty()) put("l", link) }.toString()
        val c = URL(SERVER).openConnection() as HttpURLConnection
        c.requestMethod = "POST"; c.doOutput = true
        c.connectTimeout = 10000; c.readTimeout = 15000
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        c.outputStream.use { it.write(JSONObject().put("topic", TOPIC).put("message", msg).toString().toByteArray(Charsets.UTF_8)) }
        val code = c.responseCode
        c.disconnect()
        if (code !in 200..299) throw Exception("HTTP $code")
    }

    fun all(): List<Post> {
        val a = try { JSONArray(Prefs.postsList) } catch (_: Exception) { JSONArray() }
        return (0 until a.length()).map { a.getJSONObject(it) }
            .map { Post(it.optString("id"), it.optLong("time"), it.optString("title"), it.optString("body"), it.optString("link")) }
    }

    /** Saves a post; false if it was already saved. */
    @Synchronized fun add(p: Post): Boolean {
        val list = all()
        if (list.any { it.id == p.id }) return false
        val a = JSONArray()
        (listOf(p) + list).take(60).forEach {
            a.put(JSONObject().put("id", it.id).put("time", it.time).put("title", it.title).put("body", it.body).put("link", it.link))
        }
        Prefs.postsList = a.toString()
        Prefs.postsUnread = Prefs.postsUnread + 1
        return true
    }

    private fun readSet() = Prefs.postsRead.split(',').filter { it.isNotEmpty() }.toSet()
    fun isRead(id: String) = id in readSet()
    fun unreadCount(): Int { val r = readSet(); return all().count { it.id !in r } }
    @Synchronized fun markRead(id: String) {
        if (isRead(id)) return
        val keep = all().map { it.id }.toSet()
        Prefs.postsRead = (readSet().filter { it in keep } + id).joinToString(",")
    }
    @Synchronized fun markAllRead() { Prefs.postsRead = all().joinToString(",") { it.id } }

    @Synchronized fun delete(id: String) {
        val a = JSONArray()
        all().filter { it.id != id }.forEach {
            a.put(JSONObject().put("id", it.id).put("time", it.time).put("title", it.title).put("body", it.body).put("link", it.link))
        }
        Prefs.postsList = a.toString()
    }
}

/** Adds https:// when the admin typed a bare address like youtube.com/... */
fun fixLink(l: String): String {
    val t = l.trim()
    if (t.isEmpty()) return ""
    return if (Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(t)) t else "https://$t"
}
