package network.wilburn.hoaviolation;

/** Written by tools/gen_assets.py: hit-box half-width and height, in pixels, per block. */
public final class Gen {
    private Gen() {}

    public static int[] dim(String id) {
        return switch (id) {
            case "bug_zapper" -> new int[] {7, 16};
            case "cutout_cow" -> new int[] {8, 11};
            case "cutout_gardener" -> new int[] {7, 12};
            case "flamingo" -> new int[] {8, 16};
            case "gazing_ball" -> new int[] {4, 16};
            case "gnome_fishing" -> new int[] {8, 16};
            case "gnome_lantern" -> new int[] {8, 16};
            case "gnome_napping" -> new int[] {6, 14};
            case "gnome_wheelbarrow" -> new int[] {8, 16};
            case "inflatable_ghost" -> new int[] {8, 16};
            case "inflatable_snowman" -> new int[] {8, 16};
            case "inflatable_turkey" -> new int[] {8, 16};
            case "lawn_couch" -> new int[] {8, 13};
            case "mailbox" -> new int[] {6, 16};
            case "minecart_on_blocks" -> new int[] {8, 9};
            case "plastic_deer" -> new int[] {8, 16};
            case "plastic_owl" -> new int[] {6, 15};
            case "porch_goose" -> new int[] {7, 16};
            case "recliner" -> new int[] {8, 15};
            case "sign_beware_of_dog" -> new int[] {6, 15};
            case "sign_creeper_crossing" -> new int[] {6, 16};
            case "sign_live_laugh_mine" -> new int[] {6, 14};
            case "tire_planter" -> new int[] {6, 4};
            case "toilet_planter" -> new int[] {8, 14};
            case "whirligig" -> new int[] {7, 16};
            case "wind_chimes" -> new int[] {7, 16};
            default -> new int[] {8, 16};
        };
    }
}
