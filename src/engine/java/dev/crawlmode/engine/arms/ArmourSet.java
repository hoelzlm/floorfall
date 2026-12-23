package dev.crawlmode.engine.arms;

public record ArmourSet(
        String id, int helmet, int chestplate, int leggings, int boots, int durability,
        double selfBlastShare, int rescueCooldownSeconds) {
    private static final int PIECES = 4;

    public boolean isComplete(int piecesWorn) {
        return piecesWorn >= PIECES;
    }

    public double ownBlast(double damage, int piecesWorn) {
        return isComplete(piecesWorn) ? damage * selfBlastShare : damage;
    }
}
