package org.firstinspires.ftc.teamcode.Scrimmage.teleop;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.Scrimmage.BotConstants;
import org.firstinspires.ftc.teamcode.Scrimmage.mechanisms.Drivetrain;
import org.firstinspires.ftc.teamcode.Scrimmage.mechanisms.ShootingSystem;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@TeleOp
public class ReloadedTeleop extends OpMode {
    Drivetrain drivetrain = new Drivetrain(true);
    ShootingSystem shootingSystem = new ShootingSystem();
    BotConstants botConstants = new BotConstants();
    Follower follower;

    @Override
    public void init() {
        botConstants.initMotors(hardwareMap);
        follower = Constants.create(hardwareMap);
        drivetrain.init(hardwareMap,follower);

        telemetry.addLine("init complete");
    }



    @Override
    public void loop() {
        follower.update();

        Pose pose = follower.pose();

        drivetrain.driverControlled(gamepad1);
        shootingSystem.update(gamepad1,pose.x(), pose.y());


        telemetry.addData("x", pose.x());
        telemetry.addData("y", pose.y());
        telemetry.addData("heading", Math.toDegrees(pose.heading()));
        telemetry.update();


    }
}
