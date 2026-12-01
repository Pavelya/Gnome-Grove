package sixthstone.engine

/**
 * A hash map from [Long] keys (below 2^63) to small values 0..127, kept in two flat arrays, so a
 * million positions cost a few megabytes instead of a hundred.
 */
internal class LongByteMap(initialBits: Int = 12) {
    private var bits = initialBits
    private var keys = LongArray(1 shl bits)
    private var values = ByteArray(1 shl bits)

    var size: Int = 0
        private set

    /** The value stored for [key], or -1 if none is. */
    operator fun get(key: Long): Int {
        val stored = key or Long.MIN_VALUE
        val mask = keys.size - 1
        var i = slot(stored)
        while (true) {
            val k = keys[i]
            if (k == 0L) return -1
            if (k == stored) return values[i].toInt()
            i = (i + 1) and mask
        }
    }

    operator fun set(key: Long, value: Int) {
        require(key >= 0 && value in 0..127) { "Key $key or value $value out of range" }
        if ((size + 1) * 3 > keys.size * 2) grow()
        insert(key or Long.MIN_VALUE, value.toByte())
    }

    /** Calls [action] with every key and value, in no particular order. */
    inline fun forEach(action: (key: Long, value: Int) -> Unit) {
        val k = keysForIteration()
        val v = valuesForIteration()
        for (i in k.indices) if (k[i] != 0L) action(k[i] and Long.MAX_VALUE, v[i].toInt())
    }

    @PublishedApi internal fun keysForIteration(): LongArray = keys

    @PublishedApi internal fun valuesForIteration(): ByteArray = values

    // A stored key always has its top bit set, so 0 marks an empty slot.
    private fun insert(stored: Long, value: Byte) {
        val mask = keys.size - 1
        var i = slot(stored)
        while (true) {
            val k = keys[i]
            if (k == 0L) {
                keys[i] = stored
                values[i] = value
                size++
                return
            }
            if (k == stored) {
                values[i] = value
                return
            }
            i = (i + 1) and mask
        }
    }

    private fun slot(stored: Long): Int = ((stored * -7046029254386353131L) ushr (64 - bits)).toInt()

    private fun grow() {
        val oldKeys = keys
        val oldValues = values
        bits++
        keys = LongArray(1 shl bits)
        values = ByteArray(1 shl bits)
        size = 0
        for (i in oldKeys.indices) if (oldKeys[i] != 0L) insert(oldKeys[i], oldValues[i])
    }
}
