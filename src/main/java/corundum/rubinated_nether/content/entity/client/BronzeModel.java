package corundum.rubinated_nether.content.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import corundum.rubinated_nether.content.TarnishStage;
import corundum.rubinated_nether.content.entity.BronzeEntity;
import corundum.rubinated_nether.content.entity.animation.BronzeAnimations;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class BronzeModel<T extends BronzeEntity> extends HierarchicalModel<T> {

    private final ModelPart root;
    private final ModelPart bronze;
    private final ModelPart head;
    private final ModelPart windup;
    private final ModelPart rods;
    private final ModelPart[] rodRoots = new ModelPart[6];
    private final ModelPart[] rodCubes = new ModelPart[6];

    private static final float ROD_LIFT = 18.72F;
    private static final float ROD_REACH = 6.2F;
    private static final float FINAL_ROD_REACH = 5.0F;
    private static final float RAM_RADIUS = 18.0F;
    private static final float RAM_MAX_PITCH = 89.9F;
    private static final float HEAD_CENTER_OFFSET = 5.0F;

    public BronzeModel(ModelPart root) {
        this.root = root.getChild("root");
        this.bronze = this.root.getChild("bronze");
        this.head = this.bronze.getChild("head");
        this.windup = head.getChild("windup");
        this.rods = this.bronze.getChild("rods");
        for (int i = 0; i < this.rodRoots.length; i++) {
            ModelPart rod = this.rods.getChild("rod" + (i + 1));
            ModelPart holder = (i == 0 || i == 2) ? rod : rod.getChild("rod_" + (i + 1));
            this.rodRoots[i] = rod;
            this.rodCubes[i] = holder.getChild("cube_r" + (i + 1));
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition root = partdefinition.addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

        PartDefinition bronze = root.addOrReplaceChild("bronze", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition head = bronze.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 12).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -12.0F, 0.0F));

        PartDefinition windup = head.addOrReplaceChild("windup", CubeListBuilder.create().texOffs(39, 14).mirror().addBox(-5.0F, -6.0F, 0.0F, 10.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(49, 24).addBox(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 0.0F));

        PartDefinition rods = bronze.addOrReplaceChild("rods", CubeListBuilder.create(), PartPose.offset(0.0F, -1.0F, 0.0F));

        PartDefinition rod1 = rods.addOrReplaceChild("rod1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r1 = rod1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        PartDefinition rod2 = rods.addOrReplaceChild("rod2", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));

        PartDefinition rod_2 = rod2.addOrReplaceChild("rod_2", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r2 = rod_2.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        PartDefinition rod3 = rods.addOrReplaceChild("rod3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.1416F, 0.0F));

        PartDefinition cube_r3 = rod3.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        PartDefinition rod4 = rods.addOrReplaceChild("rod4", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.0472F, 0.0F));

        PartDefinition rod_4 = rod4.addOrReplaceChild("rod_4", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r4 = rod_4.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        PartDefinition rod5 = rods.addOrReplaceChild("rod5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));

        PartDefinition rod_5 = rod5.addOrReplaceChild("rod_5", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r5 = rod_5.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        PartDefinition rod6 = rods.addOrReplaceChild("rod6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.0944F, 0.0F));

        PartDefinition rod_6 = rod6.addOrReplaceChild("rod_6", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

        PartDefinition cube_r6 = rod_6.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(12, 38).addBox(1.7189F, -12.2678F, -1.0F, 2.0F, 11.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.4363F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(BronzeEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        if(!entity.isBurrowed()) {
            this.applyHeadRotation(netHeadYaw, headPitch);
            this.head.y = this.head.getInitialPose().y;
        } else {
            this.applyHeadRotation(0, 0);
            this.head.y = this.head.y + 2.3F;
        }

        if(!entity.ramAnimationState.isStarted() && !entity.isBurrowed()
                && !entity.crouchAnimationState.isStarted() && !entity.leapAnimationState.isStarted()
                && !entity.diveAnimationState.isStarted() && !entity.isCrystallized())
            this.animateWalk(BronzeAnimations.MOVE, limbSwing, limbSwingAmount, 4f, 54);

        this.animate(entity.idleAnimationState, BronzeAnimations.IDLE, ageInTicks, 1f);
        this.animate(entity.unaffectedAttackAnimationState, BronzeAnimations.BASH, ageInTicks, 1f);
        this.animate(entity.defendAnimationState, BronzeAnimations.DEFEND, ageInTicks, 1f);
        this.animate(entity.stunAnimationState, BronzeAnimations.STUNNED, ageInTicks, 1f);
        this.animate(entity.drillAnimationState, BronzeAnimations.DRILL_DOWN, ageInTicks, 1f);
        this.animate(entity.undergroundWalkAnimationState, BronzeAnimations.MOVE_UNDERGROUND, ageInTicks, 1f);
        this.animate(entity.ambushAnimationState, BronzeAnimations.DRILL_UP, ageInTicks, 1f);
        this.animate(entity.shockwaveAnimationState, BronzeAnimations.SHOCKWAVE, ageInTicks, 1f);
        this.animate(entity.ramAnimationState, BronzeAnimations.RAM, ageInTicks, 1f);
        this.animate(entity.crouchAnimationState, BronzeAnimations.CROUCH, ageInTicks, 1f);
        this.animate(entity.leapAnimationState, BronzeAnimations.LEAP, ageInTicks, 1f);
        this.animate(entity.diveAnimationState, BronzeAnimations.DIVE, ageInTicks, 1f);
        this.animate(entity.slamAnimationState, BronzeAnimations.SLAM, ageInTicks, 1f);

        if (entity.getTarnishLevel().equals(TarnishStage.CORRODED)
                && !entity.undergroundWalkAnimationState.isStarted() && !entity.drillAnimationState.isStarted()) {
            this.rods.yRot = -ageInTicks * 15.0F * Mth.DEG_TO_RAD;
        }

        if (entity.ramAnimationState.isStarted() && !entity.isCrystallized()) {
            this.pitchRamBundle(headPitch);
        }

        if (entity.isCrystallized()) {
            this.applyCrystallizedRods(entity, ageInTicks, netHeadYaw, headPitch);
        } else {
            for (ModelPart rod : this.rodRoots) {
                rod.visible = true;
            }
        }
    }

    private void pitchRamBundle(float headPitch) {
        double pitch = Mth.clamp(headPitch, -RAM_MAX_PITCH, RAM_MAX_PITCH) * Mth.DEG_TO_RAD;
        double[][] pose = mul(rotX(pitch), mul(rotZ(this.rods.zRot), mul(rotY(this.rods.yRot), rotX(this.rods.xRot))));
        this.rods.xRot = (float) Math.atan2(pose[2][1], pose[2][2]);
        this.rods.yRot = (float) -Math.asin(Mth.clamp(pose[2][0], -1.0, 1.0));
        this.rods.zRot = (float) Math.atan2(pose[1][0], pose[0][0]);
        // The head turns around its own pivot (the bottom of the head), not its centre, so the centre the
        // bundle has to stay lined up with moves as the head pitches.
        this.rods.y += RAM_RADIUS * (float) Math.sin(pitch) + HEAD_CENTER_OFFSET * (1.0F - (float) Math.cos(pitch));
        this.rods.z += RAM_RADIUS * (1.0F - (float) Math.cos(pitch)) - HEAD_CENTER_OFFSET * (float) Math.sin(pitch);
    }

    private static double[][] rotX(double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new double[][]{{1, 0, 0}, {0, c, -s}, {0, s, c}};
    }

    private static double[][] rotY(double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new double[][]{{c, 0, s}, {0, 1, 0}, {-s, 0, c}};
    }

    private static double[][] rotZ(double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        return new double[][]{{c, -s, 0}, {s, c, 0}, {0, 0, 1}};
    }

    private static double[][] mul(double[][] a, double[][] b) {
        double[][] r = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                r[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j];
            }
        }
        return r;
    }

    private void applyCrystallizedRods(BronzeEntity entity, float ageInTicks, float netHeadYaw, float headPitch) {
        int count = Mth.clamp(entity.getRodCount(), 0, this.rodRoots.length);
        float partial = ageInTicks - entity.tickCount;
        float bodyYaw = Mth.rotLerp(partial, entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
        float spin = entity.getRodSpin(partial);
        boolean aiming = count > 1 && entity.isRodAiming();
        int aimSlot = entity.getRodAimSlot();
        float aimProgress = entity.getRodAimProgress(partial);
        float aimBlend = aiming ? aimProgress * aimProgress * (3.0F - 2.0F * aimProgress) : 0.0F;

        this.rods.y = this.rods.getInitialPose().y - ROD_LIFT;

        for (int i = 0; i < this.rodRoots.length; i++) {
            boolean active = i < count;
            this.rodRoots[i].visible = active;
            if (!active) {
                continue;
            }

            float yaw;
            float pitch = 0.0F;
            float reach;
            if (count == 1) {
                yaw = netHeadYaw * Mth.DEG_TO_RAD + Mth.HALF_PI;
                pitch = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -1.0F, 1.0F);
                reach = FINAL_ROD_REACH;
            } else {
                yaw = spin + Mth.TWO_PI * entity.getRodSlot(i, count, partial) - bodyYaw;
                reach = ROD_REACH;
                if (aiming && i == aimSlot) {
                    // Yaw needs no extra turn: the whole ring is already rotated so this rod faces the target.
                    reach = Mth.lerp(aimBlend, ROD_REACH, FINAL_ROD_REACH);
                    pitch = Mth.clamp(headPitch * Mth.DEG_TO_RAD, -1.0F, 1.0F) * aimBlend;
                }
            }

            this.rodRoots[i].yRot = yaw;
            this.rodCubes[i].x = reach;
            this.rodCubes[i].zRot = Mth.HALF_PI + pitch;
        }
    }

    private void applyHeadRotation(float headYaw, float headPitch) {
        this.head.xRot = headPitch * 0.017453292F;
        this.head.yRot = headYaw * 0.017453292F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, int color) {
        root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
    }

    @Override
    public ModelPart root() {
        return root;
    }
}