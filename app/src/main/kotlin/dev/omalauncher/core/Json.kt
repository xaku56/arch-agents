package dev.omalauncher.core

import java.math.BigDecimal

sealed interface Value {
    val truthy: Boolean get() = true
}

data object Null : Value {
    override val truthy get() = false

    override fun toString() = "null"
}

@JvmInline
value class Num(
    val v: Double,
) : Value {
    override val truthy get() = v != 0.0 && !v.isNaN()

    override fun toString(): String {
        val a = kotlin.math.abs(v)
        if (v == Math.rint(v) && a < 1e15) return v.toLong().toString()
        if (a >= 1e-3 && a < 1e7 || !v.isFinite()) return v.toString()
        val d = BigDecimal(v.toString()).stripTrailingZeros()
        if (a >= 1e-6 && a < 1e21) return d.toPlainString()
        val digits = d.unscaledValue().abs().toString()
        val exp = digits.length - 1 - d.scale()
        val mantissa = if (digits.length == 1) digits else digits[0] + "." + digits.substring(1)
        return (if (v < 0) "-" else "") + mantissa + "e" + (if (exp >= 0) "+" else "") + exp
    }
}

@JvmInline
value class Str(
    val v: String,
) : Value {
    override val truthy get() = v.isNotEmpty()

    override fun toString() = v
}

@JvmInline
value class Bool(
    val v: Boolean,
) : Value {
    override val truthy get() = v

    override fun toString() = v.toString()
}

data class Lst(
    val items: List<Value>,
) : Value {
    override val truthy get() = items.isNotEmpty()

    override fun toString() = items.joinToString(", ", "[", "]")
}

data class Obj(
    val fields: Map<String, Value>,
) : Value {
    override val truthy get() = fields.isNotEmpty()

    override fun toString() = fields.entries.joinToString(", ", "{", "}") { (k, v) -> "$k: $v" }
}

val TRUE = Bool(true)
val FALSE = Bool(false)

fun bool(b: Boolean) = if (b) TRUE else FALSE

fun Value.num(): Double? =
    when (this) {
        is Num -> v
        is Str -> v.trim().removeSuffix("%").trim().toDoubleOrNull()
        is Bool -> if (v) 1.0 else 0.0
        else -> null
    }

fun Value?.textOrNull(): String? = this?.takeIf { it != Null }?.toString()

class JsonError(
    message: String,
) : RuntimeException(message)

object Json {
    fun parse(text: String): Value = Reader(text).run { value().also { skip(); if (i < s.length) fail("trailing text") } }

    fun parseOrText(text: String): Value = runCatching { parse(text.trim()) }.getOrElse { Str(text) }

    fun write(
        v: Value,
        limit: Int = Int.MAX_VALUE,
    ): String? = StringBuilder().takeIf { write(v, it, limit) }?.toString()

    private fun write(
        v: Value,
        out: StringBuilder,
        limit: Int,
    ): Boolean {
        if (out.length > limit) throw JsonError("JSON over ${limit shr 20}M characters")
        when (v) {
            Null -> out.append("null")
            is Bool -> out.append(v.v)
            is Num -> if (v.v.isFinite()) out.append(v.toString()) else out.append("null")
            is Str -> quote(v.v, out)
            is Lst -> {
                out.append('[')
                v.items.forEachIndexed { i, x ->
                    if (i > 0) out.append(',')
                    if (!write(x, out, limit)) return false
                }
                out.append(']')
            }
            is Obj -> {
                out.append('{')
                v.fields.entries.forEachIndexed { i, (k, x) ->
                    if (i > 0) out.append(',')
                    quote(k, out)
                    out.append(':')
                    if (!write(x, out, limit)) return false
                }
                out.append('}')
            }
        }
        return true
    }

    private fun quote(
        s: String,
        out: StringBuilder,
    ) {
        out.append('"')
        for (c in s) {
            when (c) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (c < ' ') out.append("\\u%04x".format(c.code)) else out.append(c)
            }
        }
        out.append('"')
    }

    private const val MAX_DEPTH = 512

    private class Reader(
        val s: String,
    ) {
        var i = 0
        var depth = 0

        fun fail(msg: String): Nothing = throw JsonError("json: $msg at $i")

        fun skip() {
            while (i < s.length && s[i].isWhitespace()) i++
        }

        fun value(): Value {
            skip()
            if (i >= s.length) fail("unexpected end")
            if (depth >= MAX_DEPTH) fail("nested too deeply")
            depth++
            return when (val c = s[i]) {
                '{' -> {
                    i++
                    val fields = LinkedHashMap<String, Value>()
                    skip()
                    if (s.getOrNull(i) == '}') {
                        i++
                    } else {
                        while (true) {
                            skip()
                            if (s.getOrNull(i) != '"') fail("expected key")
                            val key = string()
                            skip()
                            if (s.getOrNull(i++) != ':') fail("expected ':'")
                            fields[key] = value()
                            skip()
                            when (s.getOrNull(i++)) {
                                ',' -> continue
                                '}' -> break
                                else -> fail("expected ',' or '}'")
                            }
                        }
                    }
                    Obj(fields)
                }
                '[' -> {
                    i++
                    val items = ArrayList<Value>()
                    skip()
                    if (s.getOrNull(i) == ']') {
                        i++
                    } else {
                        while (true) {
                            items += value()
                            skip()
                            when (s.getOrNull(i++)) {
                                ',' -> continue
                                ']' -> break
                                else -> fail("expected ',' or ']'")
                            }
                        }
                    }
                    Lst(items)
                }
                '"' -> Str(string())
                't' -> word("true", TRUE)
                'f' -> word("false", FALSE)
                'n' -> word("null", Null)
                else -> {
                    if (c != '-' && !c.isDigit()) fail("unexpected '$c'")
                    val start = i
                    i++
                    while (i < s.length && (s[i].isDigit() || s[i] in ".eE+-")) i++
                    Num(s.substring(start, i).toDoubleOrNull() ?: fail("bad number"))
                }
            }.also { depth-- }
        }

        fun word(
            w: String,
            v: Value,
        ): Value {
            if (!s.startsWith(w, i)) fail("unexpected token")
            i += w.length
            return v
        }

        fun string(): String {
            i++
            val out = StringBuilder()
            while (true) {
                if (i >= s.length) fail("unterminated string")
                when (val c = s[i++]) {
                    '"' -> return out.toString()
                    '\\' -> {
                        when (val e = s.getOrNull(i++)) {
                            'n' -> out.append('\n')
                            't' -> out.append('\t')
                            'r' -> out.append('\r')
                            'b' -> out.append('\b')
                            'f' -> out.append('\u000c')
                            'u' -> {
                                out.append(s.substring(i, (i + 4).coerceAtMost(s.length)).toIntOrNull(16)?.toChar() ?: fail("bad escape"))
                                i += 4
                            }
                            null -> fail("unterminated string")
                            else -> out.append(e)
                        }
                    }
                    else -> out.append(c)
                }
            }
        }
    }
}
