package io.github.suzakuinayaka.weirdtetris.game


class Tetromino(var type: Int) {
    var rotation = 0
    var row = 0
    var col = 3

    fun copy(): Tetromino {
        val copy = Tetromino(type)
        copy.rotation = rotation
        copy.row = row
        copy.col = col
        return copy
    }

    fun cells(): Array<IntArray> = SHAPES[type][rotation]

    fun cellsForRotation(nextRotation: Int): Array<IntArray> = SHAPES[type][nextRotation]

    fun nextRotation(): Int = (rotation + 1) % SHAPES[type].size

    class BagGenerator {
        private val bag = ArrayDeque<Int>()

        fun nextClassicType(): Int {
            if (bag.isEmpty()) {
                bag.addAll((TYPE_I..TYPE_Z).shuffled())
            }
            return bag.removeFirst()
        }

    }

    companion object {
        const val TYPE_I: Int = 0
        const val TYPE_O: Int = 1
        const val TYPE_T: Int = 2
        const val TYPE_L: Int = 3
        const val TYPE_J: Int = 4
        const val TYPE_S: Int = 5
        const val TYPE_Z: Int = 6
        const val TYPE_BOMB: Int = 7

        private val SHAPES = arrayOf(
            arrayOf(
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(0, 2), intArrayOf(0, 3)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(2, 1), intArrayOf(3, 1)),
                arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(1, 3)),
                arrayOf(intArrayOf(0, 2), intArrayOf(1, 2), intArrayOf(2, 2), intArrayOf(3, 2))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1)),
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1)),
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1)),
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 1)),
                arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 1)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(2, 1))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 2), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(2, 1), intArrayOf(2, 2)),
                arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 0)),
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(2, 1))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2)),
                arrayOf(intArrayOf(0, 1), intArrayOf(0, 2), intArrayOf(1, 1), intArrayOf(2, 1)),
                arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 2)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(2, 0), intArrayOf(2, 1))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 1), intArrayOf(0, 2), intArrayOf(1, 0), intArrayOf(1, 1)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 2)),
                arrayOf(intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 0), intArrayOf(2, 1)),
                arrayOf(intArrayOf(0, 0), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(2, 1))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 0), intArrayOf(0, 1), intArrayOf(1, 1), intArrayOf(1, 2)),
                arrayOf(intArrayOf(0, 2), intArrayOf(1, 1), intArrayOf(1, 2), intArrayOf(2, 1)),
                arrayOf(intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(2, 1), intArrayOf(2, 2)),
                arrayOf(intArrayOf(0, 1), intArrayOf(1, 0), intArrayOf(1, 1), intArrayOf(2, 0))
            ),
            arrayOf(
                arrayOf(intArrayOf(0, 0)),
                arrayOf(intArrayOf(0, 0)),
                arrayOf(intArrayOf(0, 0)),
                arrayOf(intArrayOf(0, 0))
            )
        )

        fun colorCodeForType(type: Int): Int = type + 1
    }
}
