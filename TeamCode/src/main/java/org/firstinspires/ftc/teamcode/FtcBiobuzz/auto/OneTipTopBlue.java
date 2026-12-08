package org.firstinspires.ftc.teamcode.FtcBiobuzz.auto;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.INTAKE;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_MOTOR;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_SERVO;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.ShootingSystem;
import org.firstinspires.ftc.teamcode.pedro.Constants;

/**
 * Autonomous, blue alliance by default. Flip the alliance during init.
 * <pre>
 *   options               switch alliance   (init only; telemetry "red alliance?")
 * </pre>
 *
 * Map: docs/controls/onetiptopblue.html
 */
@Autonomous
public class OneTipTopBlue extends OpMode {
    boolean redAlliance = false;
    boolean hasPressed = false;
    ShootingSystem shootingSystem = new ShootingSystem();
    BotConstants botConstants = new BotConstants();
    Follower follower;



    ElapsedTime timer = new ElapsedTime();
    private boolean hasRan = false;


    private enum RobotState{
        SHOOT,
        PARK
    }




    private final PoseFactory poseFactory = PoseFactory.degrees();





    Pose start = poseFactory.of(56, 9, 90);
    Pose park = poseFactory.of(9, 90, 90);



    public Path parkPath() {
        return Paths.line(start, park).constant(90);
    }


    RobotState robotState = RobotState.SHOOT;


    public void autoPathUpdate(){
        switch (robotState){
            case SHOOT:
                if(shootingSystem.getState() == ShootingSystem.shooterState.IDLE){
                    shootingSystem.setState(ShootingSystem.shooterState.SPINNING_UP);
                }
                shootingSystem.updateAuto();


                if(timer.seconds() >= 5){
                    shootingSystem.setState(ShootingSystem.shooterState.IDLE);
                    shootingSystem.updateAuto();
                    robotState = RobotState.PARK;
                }

                break;

            case PARK:
                if(!hasRan){
                    follower.follow(parkPath());
                    hasRan = true;
                }


        }



    }


    @Override
    public void init() {
        poseFactory.mirrorY(72);
        botConstants.initMotors(hardwareMap);
        follower = Constants.create(hardwareMap);



        follower.setPose(start);



        timer.reset();
    }

    @Override
    public void init_loop() {
        telemetry.addData("red alliance?", redAlliance);
        if (gamepad1.options && !hasPressed) {
            redAlliance = !redAlliance;
            hasPressed = true;
        }

        if (!gamepad1.options) {
            hasPressed = false;
        }
    }

    @Override
    public void loop() {
        follower.update();
        autoPathUpdate();

        INTAKE.setPower(shootingSystem.intakePower());
        TRANSFER_SERVO.setPower(shootingSystem.getServoPower());
        TRANSFER_MOTOR.setPower(shootingSystem.transferPower());


        telemetry.addData("x",follower.pose().x());
        telemetry.addData("y", follower.pose().y());
        telemetry.addData("heading", Math.toDegrees(follower.pose().heading()));
        telemetry.addData("Robot state", robotState);
        telemetry.addData("Time", timer.seconds());
        telemetry.update();

    }
}