package org.firstinspires.ftc.teamcode.FtcBiobuzz.teleop;

import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.FLYWHEEL1;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.INTAKE;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_MOTOR;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_SERVO;

import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.Intake;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.Transfer;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.Drivetrain;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.ShootingSystem;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Competition TeleOp. One driver on gamepad 1.
 * <pre>
 *   left stick            drive / strafe
 *   right stick           turn
 *   a / b                 shoot (hold)
 *   right / left trigger  flywheel speed up / down   (by 50)
 *   dpad up / down        step size up / down   (telemetry only for now)
 *   right bumper          intake in (hold)
 *   left bumper           intake out at half speed (hold)
 *   x                     run the transfer backwards (hold)
 * </pre>
 *
 * Map: docs/controls/reloadedteleop.html
 */
@TeleOp
public class ReloadedTeleop extends OpMode {
    Intake intake = new Intake();
    Transfer transfer = new Transfer();
    Drivetrain drivetrain = new Drivetrain(false);
    ShootingSystem shootingSystem = new ShootingSystem();
    BotConstants botConstants = new BotConstants();
    boolean hasPressed = false;
    Follower follower;

    private double[] stepSizes = {5,10,50,100};
    private int stepIndex = 0;
    @Override
    public void init() {
        botConstants.initMotors(hardwareMap);
        follower = Constants.create(hardwareMap);
        drivetrain.init(hardwareMap,follower);

        telemetry.addLine("init complete");
    }

    @Override
    public void start() {
        Scheduler.reset();
    }

    @Override
    public void loop() {
        Scheduler.execute();
        follower.update();

        Pose pose = follower.pose();




        if(gamepad1.right_trigger >= 0.5 && !hasPressed){
            shootingSystem.setTargetVelocity(shootingSystem.getTargetVelocity() + 50);
            //kV += stepSizes[stepIndex];
            hasPressed = true;
        }
        if(gamepad1.left_trigger >= 0.5 && !hasPressed){
            shootingSystem.setTargetVelocity(shootingSystem.getTargetVelocity() - 50);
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


        if(gamepad1.left_bumper){
            intake.intakeOut();
            intake.intakeSlow();
            transfer.out();
            transfer.slow();
        }
        else if(gamepad1.right_bumper){
            intake.intakeIn();
            intake.intakeFast();
            transfer.idle();
        }
        else {
            Scheduler.schedule(intake.off().setPriority(-1));
        }

        if(gamepad1.a){
            Scheduler.schedule(shootingSystem.on());
        }
        else {
            Scheduler.schedule(shootingSystem.off());
        }












        drivetrain.driverControlled(gamepad1);
        intake.periodic();
        transfer.periodic();
        shootingSystem.periodic();






        telemetry.addData("x", pose.x());
        telemetry.addData("y", pose.y());
        telemetry.addData("heading", Math.toDegrees(pose.heading()));
        telemetry.addData("step size", stepSizes[stepIndex]);
        telemetry.addData("Target flywheel velocity", shootingSystem.getTargetVelocity());
        telemetry.addData("Flywheel velocity", shootingSystem.getCurFlywheelVelocity());
        telemetry.update();


    }
}
