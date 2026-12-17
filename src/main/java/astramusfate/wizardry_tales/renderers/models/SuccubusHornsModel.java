package astramusfate.wizardry_tales.renderers.models;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

public class SuccubusHornsModel extends ModelBase {
    private final ModelRenderer[] horns;

    public SuccubusHornsModel() {
        textureWidth = 32;
        textureHeight = 32;

        horns = new ModelRenderer[6]; // Six elements from the JSON

        // Define each horn based on the JSON data
        horns[0] = createHorn(-2, 0, 7, 3, 5, 5, 22.5F);
        horns[1] = createHorn(13, 0, 7, 5, 5, 5, 22.5F);
        horns[2] = createHorn(-1, 4, 10, 3, 5, 3, 22.5F);
        horns[3] = createHorn(14, 4, 10, 3, 5, 3, 22.5F);
        horns[4] = createHorn(0, 8, 13, 1, 3, 1, 45F);
        horns[5] = createHorn(15, 8, 13, 1, 3, 1, 45F);
    }

    private ModelRenderer createHorn(float xFrom, float yFrom, float zFrom,
                                     float width, float height, float depth,
                                     float angle) {
        ModelRenderer horn = new ModelRenderer(this);
        horn.setRotationPoint(xFrom + (width / -2), yFrom + height / -2, zFrom + depth / -2);
        horn.addBox(xFrom, yFrom, zFrom, (int) width, (int) height, (int) depth);
        setRotationAngle(horn, (float) Math.toRadians(angle), 0F, 0F); // Rotate around x-axis
        return horn;
    }

    public void render(Entity entity, float scale) {
        for (ModelRenderer horn : horns) {
            horn.render(scale);
        }
    }

    private void setRotationAngle(ModelRenderer modelRenderer, float xRot, float yRot,
                                  float zRot) {
        modelRenderer.rotateAngleX = xRot;
        modelRenderer.rotateAngleY = yRot;
        modelRenderer.rotateAngleZ = zRot;
    }
}
