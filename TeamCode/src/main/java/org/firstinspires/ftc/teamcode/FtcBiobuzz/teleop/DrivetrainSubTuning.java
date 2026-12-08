package org.firstinspires.ftc.teamcode.FtcBiobuzz.teleop;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.Drivetrain;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Drive the robot while tuning the drivetrain's heading PID. kP, kD and the step
 * size show on telemetry.
 * <pre>
 *   left stick            drive / strafe
 *   right stick           turn
 *   dpad up / down        kP up / down
 *   dpad right / left     kD up / down
 *   right / left bumper   step size up / down
 * </pre>
 *
 * Map: docs/controls/drivetrainsubtuning.html
 */
@TeleOp
public class DrivetrainSubTuning extends OpMode {
    Follower follower;
    Drivetrain drivetrain = new Drivetrain(false);
    private final PoseFactory poseFactory = PoseFactory.degrees();
    private final Pose start = poseFactory.of(9, 8.75, 0);
    double kP = 0;
    double kD = 0;
    private double[] stepSizes = {0.0001, 0.001,0.01,0.1};
    private int stepIndex = 0;

    boolean hasPressed = false;

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(start);
        drivetrain.init(hardwareMap, follower);
    }


    public void tunePID(){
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


        if(gamepad1.right_bumper && !hasPressed){
            stepIndex = stepIndex >= stepSizes.length - 1? stepSizes.length - 1: stepIndex + 1;
            hasPressed = true;
        }
        else if(gamepad1.left_bumper && !hasPressed){
            stepIndex = stepIndex <= 0 ? 0: stepIndex - 1;
            hasPressed = true;
        }


        boolean beingPressed = gamepad1.dpad_up || gamepad1.dpad_down || gamepad1.dpad_left || gamepad1.dpad_right || gamepad1.right_bumper || gamepad1.left_bumper;
        if(!beingPressed){
            hasPressed = false;
        }


    }


    @Override
    public void loop() {
        follower.update();
        drivetrain.driverControlled(gamepad1);
        tunePID();
        drivetrain.setkP(kP);
        drivetrain.setkD(kD);

        telemetry.addData("kP", kP);
        telemetry.addData("kD", kD);
        telemetry.addData("target heading", drivetrain.getTargetHeading());
        telemetry.addData("cur heading", drivetrain.getHeading());


        telemetry.update();

    }
}
