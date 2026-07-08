package com.example.game

object Templates {
    data class Template(
        val name: String,
        val description: String,
        val icon: String,
        val blocks: List<Block>
    )

    val list = listOf(
        Template(
            name = "Casita de Ladrillo 🏠",
            description = "Una acogedora casa con paredes de ladrillo, ventanas de vidrio y techo de madera.",
            icon = "🏡",
            blocks = buildList {
                // Ground / foundation (Piedra)
                for (x in 3..6) {
                    for (y in 3..6) {
                        add(Block(x, y, 0, BlockType.PIEDRA))
                    }
                }
                // Walls (Ladrillo) at Z = 1 and Z = 2
                for (z in 1..2) {
                    for (x in 3..6) {
                        for (y in 3..6) {
                            // Only outer border (hollow inside)
                            val isBorder = x == 3 || x == 6 || y == 3 || y == 6
                            // Leave a space for a front door at (x=4, y=3)
                            val isDoor = x == 4 && y == 3
                            // Put a window of Glass on the sides
                            val isWindow = (x == 6 && y == 4) || (x == 3 && y == 4)

                            if (isBorder && !isDoor) {
                                if (isWindow && z == 2) {
                                    add(Block(x, y, z, BlockType.VIDRIO))
                                } else {
                                    add(Block(x, y, z, BlockType.LADRILLO))
                                }
                            }
                        }
                    }
                }
                // Roof (Madera) at Z = 3
                for (x in 2..7) {
                    for (y in 2..7) {
                        // Pyramidal roof
                        val distToCenter = maxOf(
                            kotlin.math.abs(x - 4.5f),
                            kotlin.math.abs(y - 4.5f)
                        )
                        if (distToCenter <= 1.5f) {
                            add(Block(x, y, 3, BlockType.MADERA))
                        }
                    }
                }
                // Top tip of the roof (Madera) at Z = 4
                add(Block(4, 4, 4, BlockType.MADERA))
                add(Block(5, 4, 4, BlockType.MADERA))
                add(Block(4, 5, 4, BlockType.MADERA))
                add(Block(5, 5, 4, BlockType.MADERA))
            }
        ),
        Template(
            name = "Torre de Castillo 🏰",
            description = "Una imponente torre medieval de piedra con almenas y un tesoro de oro en el centro.",
            icon = "🛡️",
            blocks = buildList {
                // Base
                for (x in 3..7) {
                    for (y in 3..7) {
                        add(Block(x, y, 0, BlockType.PIEDRA))
                    }
                }
                // Walls Z = 1 to 4
                for (z in 1..4) {
                    for (x in 3..7) {
                        for (y in 3..7) {
                            val isBorder = x == 3 || x == 7 || y == 3 || y == 7
                            val isDoor = (x == 5 && y == 3 && z <= 2)
                            if (isBorder && !isDoor) {
                                add(Block(x, y, z, BlockType.PIEDRA))
                            }
                        }
                    }
                }
                // Floor inside top of the castle
                for (x in 4..6) {
                    for (y in 4..6) {
                        add(Block(x, y, 4, BlockType.PIEDRA))
                    }
                }
                // Treasure block of Gold inside at Z = 1
                add(Block(5, 5, 1, BlockType.ORO))
                add(Block(5, 5, 2, BlockType.AGUA)) // Magic water font!

                // Battlements Z = 5 (Almenas)
                for (x in 3..7) {
                    for (y in 3..7) {
                        val isBorder = x == 3 || x == 7 || y == 3 || y == 7
                        // Alternate blocks for crenellations
                        val isCrenellation = (x + y) % 2 == 0
                        if (isBorder && isCrenellation) {
                            add(Block(x, y, 5, BlockType.PIEDRA))
                        }
                    }
                }
            }
        ),
        Template(
            name = "Pirámide del Sol ☀️",
            description = "Una gran pirámide escalonada de arena con una cúspide brillante de oro puro.",
            icon = "🔺",
            blocks = buildList {
                // Layer 1 (5x5) at Z = 0
                for (x in 2..8) {
                    for (y in 2..8) {
                        add(Block(x, y, 0, BlockType.ARENA))
                    }
                }
                // Layer 2 (4x4) at Z = 1
                for (x in 3..7) {
                    for (y in 3..7) {
                        add(Block(x, y, 1, BlockType.ARENA))
                    }
                }
                // Layer 3 (3x3) at Z = 2
                for (x in 4..6) {
                    for (y in 4..6) {
                        add(Block(x, y, 2, BlockType.ARENA))
                    }
                }
                // Cusp (1x1) at Z = 3 (Gold)
                add(Block(5, 5, 3, BlockType.ORO))
            }
        ),
        Template(
            name = "Árbol Ancestral 🌳",
            description = "Un árbol majestuoso con un tronco grueso de madera y una abundante copa de hojas verdes.",
            icon = "🌿",
            blocks = buildList {
                // Trunk at (5,5) from Z=0 to Z=3
                add(Block(5, 5, 0, BlockType.MADERA))
                add(Block(5, 5, 1, BlockType.MADERA))
                add(Block(5, 5, 2, BlockType.MADERA))
                add(Block(5, 5, 3, BlockType.MADERA))

                // Leaves layer 1 (Z = 3) - 5x5 around the trunk
                for (x in 3..7) {
                    for (y in 3..7) {
                        if (x != 5 || y != 5) {
                            add(Block(x, y, 3, BlockType.HOJAS))
                        }
                    }
                }
                // Leaves layer 2 (Z = 4) - 3x3
                for (x in 4..6) {
                    for (y in 4..6) {
                        add(Block(x, y, 4, BlockType.HOJAS))
                    }
                }
                // Top leaf at Z = 5
                add(Block(5, 5, 5, BlockType.HOJAS))
            }
        )
    )
}
