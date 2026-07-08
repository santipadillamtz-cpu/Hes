package com.example.game

import com.squareup.moshi.JsonClass

data class Block(
    val x: Int,
    val y: Int,
    val z: Int,
    val type: BlockType
) {
    fun toData(): BlockData = BlockData(x, y, z, type.id)
}

@JsonClass(generateAdapter = true)
data class BlockData(
    val x: Int,
    val y: Int,
    val z: Int,
    val typeId: String
) {
    fun toBlock(): Block? {
        val blockType = BlockType.values().find { it.id == typeId } ?: return null
        return Block(x, y, z, blockType)
    }
}
