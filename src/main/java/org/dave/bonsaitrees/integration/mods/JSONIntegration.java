package org.dave.bonsaitrees.integration.mods;

import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import net.minecraft.block.BlockSapling;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.dave.bonsaitrees.api.*;
import org.dave.bonsaitrees.misc.ConfigurationHandler;
import org.dave.bonsaitrees.soils.BonsaiSoil;
import org.dave.bonsaitrees.utility.Logz;
import org.dave.bonsaitrees.utility.ResourceLoader;
import org.dave.bonsaitrees.utility.SerializationHelper;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Random;

// Note: we are not using a BonsaiIntegration annotation here, because we are
// loading and using this class ourselves!
public class JSONIntegration implements IBonsaiIntegration {
    @Override
    public void registerTrees(ITreeTypeRegistry registry) {
        ResourceLoader loader = new ResourceLoader(ConfigurationHandler.treeTypesDir, "assets/bonsaitrees/config/types.d/");
        for(Map.Entry<String, InputStream> entry : loader.getResources().entrySet()) {
            String filename = entry.getKey();

            if(!filename.endsWith(".json")) {
                closeQuietly(entry.getValue());
                continue;
            }

            Logz.debug("  > Loading tree type from file: '%s'", filename);
            try(InputStream is = entry.getValue();
                JsonReader reader = new JsonReader(new InputStreamReader(is))) {
                TreeTypeSimple treeType = SerializationHelper.GSON.fromJson(reader, TreeTypeSimple.class);
                if(treeType == null) {
                    Logz.info("Could not load tree type from file '%s': empty or invalid content", filename);
                    continue;
                } 
                registry.registerTreeType(this, treeType);
            } catch(JsonParseException e) {
                Logz.info("Could not load tree type from file '%s': %s", filename, e.getLocalizedMessage());
            } catch(IOException e) {
                Logz.info("Could not read tree type file '%s': %s", filename, e.getLocalizedMessage());
            }
        }
    }

    @Override
    public void registerSoils(IBonsaiSoilRegistry registry) {
        ResourceLoader loader = new ResourceLoader(ConfigurationHandler.soilsDir, "assets/bonsaitrees/config/soils.d/");
        for(Map.Entry<String, InputStream> entry : loader.getResources().entrySet()) {
            String filename = entry.getKey();
            if(!filename.endsWith(".json")) {
                closeQuietly(entry.getValue());
                continue;
            }

            Logz.debug("  > Loading soils from file: '%s'", filename);
            try(InputStream is = entry.getValue();
                JsonReader reader = new JsonReader(new InputStreamReader(is))) {
                List<BonsaiSoil> soils = SerializationHelper.GSON.fromJson(reader, new TypeToken<List<BonsaiSoil>>(){}.getType());
                if(soils == null) {
                    Logz.info("Could not load soils from file '%s': empty or invalid content", filename);
                    continue;
                }
                for(BonsaiSoil soil : soils) {
                    registry.registerBonsaiSoilIntegration(this, soil);
                }
            } catch(JsonParseException e) {
                Logz.info("Could not load soils from file '%s': %s", filename, e.getLocalizedMessage());
            } catch(IOException e) {
                Logz.info("Could not read soils file '%s': %s", filename, e.getLocalizedMessage());
            }
        }
    }

    @Override
    public void generateTree(IBonsaiTreeType type, World world, BlockPos pos, Random rand) {
        if(!(type instanceof TreeTypeSimple)) {
            return;
        }

        TreeTypeSimple simpleType = (TreeTypeSimple)type;
        if(simpleType.getWorldGen() != null) {
            simpleType.getWorldGen().generate(world, rand, pos);
        } else if(simpleType.getExampleStack().getItem() instanceof ItemBlock && ((ItemBlock) simpleType.getExampleStack().getItem()).getBlock() instanceof BlockSapling) {
            BlockSapling saplingBlock = (BlockSapling) ((ItemBlock) simpleType.getExampleStack().getItem()).getBlock();
            saplingBlock.generateTree(world, pos, saplingBlock.getStateFromMeta(simpleType.getExampleStack().getMetadata()), rand);
        }
    }

    private static void closeQuietly(InputStream is) {
        if(is == null) {
            return;
        }
        try {
            is.close();
        } catch(IOException ignored) {}
    }
}
