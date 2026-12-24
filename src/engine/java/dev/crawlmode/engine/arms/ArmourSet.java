package dev.crawlmode.engine.arms;

public record ArmourSet(String id, int helmet, int chestplate, int leggings, int boots, int durability, SetPower power) {
    private static final int PIECES = 4;

    public static boolean isComplete(int piecesWorn) {
        return piecesWorn >= PIECES;
    }
}
