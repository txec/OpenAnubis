package net.anubis.client.util;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public record ChunkFlagInfo(
   long chunkKey,
   int score,
   int contributorsTotal,
   int contributorCount,
   int threshold,
   int sides,
   boolean loaded,
   boolean notCleared,
   boolean holeFilter,
   boolean holePass,
   int ownWeight,
   int[] byKind,
   List<Contributor> contributors
) {
   public static final String[] KIND_NAMES = new String[]{
      "Kelp",
      "Cave Vines",
      "Weeping Vines",
      "Bamboo",
      "Sugar Cane",
      "Cactus",
      "Cocoa",
      "Sweet Berries",
      "Nether Wart",
      "Crops",
      "Stems",
      "Amethyst",
      "Vines",
      "Leaves",
      "Grass & Dirt",
      "Propagules",
      "Eyeblossoms",
      "Snow",
      "Ice"
   };

   @Environment(EnvType.CLIENT)
   public record Contributor(long chunkKey, int weight, int[] byKind) {
   }
}
