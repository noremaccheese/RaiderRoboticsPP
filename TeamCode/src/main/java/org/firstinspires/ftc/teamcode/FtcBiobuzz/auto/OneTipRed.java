package org.firstinspires.ftc.teamcode.FtcBiobuzz.auto;

import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.groups.Groups.sequential;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;

import com.pedropathing.api.Paths;
import com.pedropathing.api.PoseFactory;
import com.pedropathing.follower.Follower;
import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.math.Pose;
import com.pedropathing.paths.Path;
import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms.ShootingSystem;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants;
import org.firstinspires.ftc.teamcode.pedro.Constants;

@Autonomous
public class OneTipRed extends OpMode {
    private final PoseFactory poseFactory = PoseFactory.degrees();

    Pose start = poseFactory.of(56, 9, 90);
    Pose park = poseFactory.of(9, 90, 90);

    public Path parkPath() {
        return Paths.line(start, park).constant(90);
    }
    ShootingSystem shootingSystem = new ShootingSystem();
    BotConstants constants = new BotConstants();

    Follower follower;

    private Command autoRoutine() {
        return sequential(
                shootingSystem.on(),
                waitMs (5000),
                shootingSystem.off(),
                follow(follower, parkPath())

        );

    }


    @Override
    public void init() {
        Scheduler.reset();

        follower = Constants.create(hardwareMap);
        follower.setPose(start);

        constants.initMotors(hardwareMap);

        telemetry.addLine("init complete");
    }

    @Override
    public void start() {
        Scheduler.schedule(autoRoutine());
    }

    @Override
    public void loop() {
        Scheduler.execute();
        shootingSystem.periodic();
        follower.update();
    }
}
