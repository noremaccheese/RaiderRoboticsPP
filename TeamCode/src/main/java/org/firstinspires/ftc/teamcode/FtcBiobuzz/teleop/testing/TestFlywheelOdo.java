package org.firstinspires.ftc.teamcode.FtcBiobuzz.teleop.testing;

import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.FLYWHEEL1;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;


import org.firstinspires.ftc.teamcode.Scrimmage.mechanisms.ShootingSystem;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.OdoInfo;
import org.firstinspires.ftc.teamcode.pedro.Constants;
@Disabled
public class TestFlywheelOdo extends OpMode {
    boolean hasPressed = false;
    private double[] stepSizes = {5,10,50,100};
    private int stepIndex = 0;
    OdoInfo info = new OdoInfo();
    Follower follower;
    ShootingSystem shooter = new ShootingSystem();
    private final PoseFactory poseFactory = PoseFactory.degrees();

    private final Pose start = poseFactory.of(9, 8.75, 0);

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        info.init(follower);
        telemetry.addLine("Init complete");
    }


    @Override
    public void loop() {
        if(gamepad1.right_trigger >= 0.5 && !hasPressed){
            shooter.setTargetVelocity(shooter.getTargetVelocity() + 50);
            //kV += stepSizes[stepIndex];
            hasPressed = true;
        }
        if(gamepad1.left_trigger >= 0.5 && !hasPressed){
            shooter.setTargetVelocity(shooter.getTargetVelocity() - 50);
            //kV -= stepSizes[stepIndex];
            hasPressed = true;
        }

        if(gamepad1.dpad_up && !hasPressed){
            stepIndex = stepIndex >= stepSizes.length - 1? stepSizes.length - 1: stepIndex + 1;
            hasPressed = true;
        }
        else if(gamepad1.dpad_down && !hasPressed){
            stepIndex = stepIndex <= 0 ? 0: stepIndex - 1;
            hasPressed = true;
        }

        if((gamepad1.left_trigger < 0.5 && gamepad1.right_trigger < 0.5 && hasPressed && !gamepad1.dpad_up && !gamepad1.dpad_down)){
            hasPressed = false;
        }

        telemetry.addData("target velocity", shooter.getTargetVelocity());
        telemetry.addData("cur velocity", shooter.flywheelVelocity());
        telemetry.addData("Distance", info.distanceToHive());
        telemetry.update();

    }
}
