package za.co.neroland.nerospace.world.planet.titan.client;

import net.minecraft.resources.Identifier;

import za.co.neroland.nerospace.NerospaceCommon;
import za.co.neroland.nerospace.client.ClientEntityRenderers;
import za.co.neroland.nerospace.client.GreenxertzCreatureRenderer;
import za.co.neroland.nerospace.world.planet.titan.TitanContent;

/**
 * Client renderers for Titan's creatures, called from the single {@link ClientEntityRenderers} call site on every
 * loader. Models are baked inline (no layer registration); neither creature has a glow layer.
 */
public final class TitanEntityRenderers {

    private TitanEntityRenderers() {
    }

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(NerospaceCommon.MOD_ID, "textures/entity/titan/" + name + ".png");
    }

    public static void registerAll(ClientEntityRenderers.Sink sink) {
        sink.register(TitanContent.METHANE_SKIMMER.get(), context -> new GreenxertzCreatureRenderer(context,
                new MethaneSkimmerModel(MethaneSkimmerModel.createBodyLayer().bakeRoot()),
                tex("methane_skimmer"), 0.9F, 0.9F, 0.9F, 0.5F));
        sink.register(TitanContent.DUNE_DRIFTER.get(), context -> new GreenxertzCreatureRenderer(context,
                new DuneDrifterModel(DuneDrifterModel.createBodyLayer().bakeRoot()),
                tex("dune_drifter"), 0.9F, 0.9F, 0.9F, 0.3F));
    }
}
