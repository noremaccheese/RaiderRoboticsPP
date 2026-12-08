package org.firstinspires.ftc.teamcode.FtcBiobuzz.teleop;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.FlywheelMechanism;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants;

/**
 * Tunes the flywheel's velocity controller. Values and the step size show on
 * telemetry.
 * <pre>
 *   dpad up / down        kP up / down
 *   dpad right / left     kD up / down
 *   y / a                 kV up / down
 *   b / x                 scalar up / down
 *   right / left bumper   step size up / down
 *   right / left trigger  target velocity up / down
 *   right stick           push up to run the flywheel (hold)
 * </pre>
 *
 * Map: docs/controls/flywheeltuner.html
 */
@TeleOp
public class FlywheelTuner extends OpMode {

    private double[] stepSizes = {0.00001, 0.0001,0.001,0.01};
    private double[] powerStepSizes = {10,50,100,500};
    private double[] scalarStepSizes = {0.01,0.1,1,10};
    private int stepIndex = 0;
    private boolean hasPressed = false;
    double targetVelocity = 1000;
    double kP = 0;
    double kD = 0;
    double kV = 0;
    double scalar = 0;
    boolean runFlywheel = false;

    BotConstants constants = new BotConstants();
    FlywheelMechanism flywheel = new FlywheelMechanism();

    @Override
    public void init() {
        constants.initMotors(hardwareMap);

        telemetry.addLine("init complete");
    }

    public void controls(){
        boolean rightTrigger = gamepad1.right_trigger > 0.5;
        boolean leftTrigger = gamepad1.left_trigger > 0.5;

        if(gamepad1.dpad_up && !hasPressed){
            kP += stepSizes[stepIndex];
            hasPressed = true;
        }
        else if(gamepad1.dpad_down && !hasPressed){
            kP -= stepSizes[stepIndex];
            hasPressed = true;
        }

        if(gamepad1.dpad_right && !hasPressed){
            kD += stepSizes[stepIndex];
            hasPressed = true;
        }
        else if(gamepad1.dpad_left && !hasPressed) {
            kD -= stepSizes[stepIndex];
            hasPressed = true;
        }






        if(gamepad1.y && !hasPressed){
            kV += stepSizes[stepIndex];
            hasPressed = true;
        }
        else if(gamepad1.a && !hasPressed){
            kV -= stepSizes[stepIndex];
            hasPressed = true;
        }

        if(gamepad1.b && !hasPressed){
            scalar += scalarStepSizes[stepIndex];
            hasPressed = true;
        }
        else if(gamepad1.x && !hasPressed) {
            scalar -= scalarStepSizes[stepIndex];
            hasPressed = true;
        }

        if(gamepad1.right_bumper && !hasPressed){
            stepIndex = stepIndex >= stepSizes.length - 1? stepSizes.length - 1: stepIndex + 1;
            hasPressed = true;
        }
        else if(gamepad1.left_bumper && !hasPressed){
            stepIndex = stepIndex <= 0 ? 0: stepIndex - 1;
            hasPressed = true;
        }


        if(rightTrigger && !hasPressed) {
            targetVelocity += powerStepSizes[stepIndex];
            hasPressed = true;
        }
        if(leftTrigger && !hasPressed){
            targetVelocity -= powerStepSizes[stepIndex];
            hasPressed = true;
        }

        if(-gamepad1.right_stick_y > 0.5){
            runFlywheel = true;
        }
        else{
            runFlywheel = false;
        }


        boolean beingPressed = gamepad1.dpad_up || gamepad1.dpad_down || gamepad1.dpad_left || gamepad1.dpad_right || gamepad1.right_bumper || gamepad1.left_bumper || gamepad1.a || gamepad1.b || gamepad1.x || gamepad1.y || leftTrigger || rightTrigger;
        if(!beingPressed){
            hasPressed = false;
        }
    }

    @Override
    public void loop() {
        double curTargetVelocity = 0;


        controls();

        if(runFlywheel){
            curTargetVelocity = targetVelocity;
        }

        flywheel.runPedroFlywheel(kP,kV,curTargetVelocity);

        telemetry.addData("kP", kP);
        telemetry.addData("kD", kD);
        telemetry.addData("kV", kV);
        telemetry.addData("Step size", stepSizes[stepIndex]);
        telemetry.addData("Power step size", powerStepSizes[stepIndex]);
        telemetry.addData("scalar step size", scalarStepSizes[stepIndex]);
        telemetry.addData("Target velocity", targetVelocity);
        telemetry.addData("Current target velocity", curTargetVelocity);
        telemetry.addData("cur velocity", flywheel.getCurrentVelocity());

        telemetry.update();
    }
}
