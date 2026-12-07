package org.firstinspires.ftc.teamcode.Scrimmage.auto;

import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.B_LEFT;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.B_RIGHT;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.F_LEFT;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.F_RIGHT;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.teamcode.pedro.Constants;

@Autonomous
public class ParkAuto extends OpMode {
    double targetDistanceX = -1;
    double targetDistanceY = 2;
    double fLeftPower = 0;
    double fRightPower = 0;
    double bRightPower = 0;
    double bLeftPower = 0;

    Follower follower;
    boolean hasRan = false;

    private final PoseFactory poseFactory = PoseFactory.degrees();
    Pose start = poseFactory.of(0, 0, 0);

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(start);

        telemetry.addLine("init complete");
    }

    public void forwardPath(double targetDistance){

        double direction = Math.signum(targetDistance);





        if(Math.abs(targetDistance) >= 48){
            fLeftPower = 0.75*direction;
            fRightPower = 0.75*direction;
            bLeftPower = 0.75*direction;
            bRightPower = 0.75*direction;

        }
        else if(Math.abs(targetDistance) >= 24){
            fLeftPower = 0.5*direction;
            fRightPower = 0.5*direction;
            bLeftPower = 0.5*direction;
            bRightPower = 0.5*direction;

        }
        else if(Math.abs(targetDistance) > 0){
            fLeftPower = 0.25*direction;
            fRightPower = 0.25*direction;
            bLeftPower = 0.25*direction;
            bRightPower = 0.25*direction;

        }

        else{
            fLeftPower = 0;
            fRightPower = 0;
            bLeftPower = 0;
            bRightPower = 0;

        }



    }

    public void strafePath(double targetDistance) {


        double direction = Math.signum(targetDistance);




        if (Math.abs(targetDistance) >= 48) {
            fLeftPower = 0.75 * direction;
            fRightPower = -0.75 * direction;
            bLeftPower = -0.75 * direction;
            bRightPower = 0.75 * direction;

        } else if (Math.abs(targetDistance) >= 24) {
            fLeftPower = 0.5 * direction;
            fRightPower = -0.5 * direction;
            bLeftPower = -0.5 * direction;
            bRightPower = 0.5 * direction;

        } else if (Math.abs(targetDistance) > 0) {
            fLeftPower = 0.25 * direction;
            fRightPower = -0.25 * direction;
            bLeftPower = -0.25 * direction;
            bRightPower = 0.25 * direction;

        } else {
            fLeftPower = 0;
            fRightPower = 0;
            bLeftPower = 0;
            bRightPower = 0;

        }
    }


    @Override
    public void loop() {
        follower.update();

        Pose pose = follower.pose();



        double distanceX = targetDistanceX - pose.x();
        double distanceY = targetDistanceY - pose.y();

        if(distanceY > 0.1){
            forwardPath(distanceY);
        }
        else if(distanceX > 0.1){
            strafePath(distanceX);
        }

        F_LEFT.setPower(fLeftPower);
        F_RIGHT.setPower(fRightPower);
        B_LEFT.setPower(bLeftPower);
        B_RIGHT.setPower(bRightPower);



        telemetry.addData("x", pose.x());
        telemetry.addData("y", pose.y());
        telemetry.addData("heading", Math.toDegrees(pose.heading()));
        telemetry.update();

    }
}
