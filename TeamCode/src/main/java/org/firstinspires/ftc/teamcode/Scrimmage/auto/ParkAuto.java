package org.firstinspires.ftc.teamcode.Scrimmage.auto;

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
    Follower follower;
    boolean hasRan = false;

    private final PoseFactory poseFactory = PoseFactory.degrees();
    Pose start = poseFactory.of(0, 0, 0);
    Pose park = poseFactory.of(-3, 18, 0);


    public Path parkPath() {
        return Paths.line(start, park).constant(0);
    }

    @Override
    public void init() {
        follower = Constants.create(hardwareMap);
        follower.setPose(start);

        telemetry.addLine("init complete");
    }


    @Override
    public void loop() {
        follower.update();

        Pose pose = follower.pose();


        if(!hasRan){
            follower.follow(parkPath());
            hasRan = true;
        }

        telemetry.addData("x", pose.x());
        telemetry.addData("y", pose.y());
        telemetry.addData("heading", Math.toDegrees(pose.heading()));
        telemetry.addData("follower busy", follower.isBusy());
        telemetry.update();

    }
}
