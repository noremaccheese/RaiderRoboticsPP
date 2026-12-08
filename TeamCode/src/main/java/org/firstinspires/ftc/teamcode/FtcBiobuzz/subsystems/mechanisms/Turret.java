package org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms;
/*
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TURRET_POLLEN;

import com.pedropathing.controllers.Controller;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants;

public class Turret {

    double cpr = 0;

    boolean redAlliance = true;
    double [][] hivePosition = {
            {48,60}, //red lower
            {48,84}, //red upper
            {96,60}, //blue lower
            {96,84} // blue upper
    };

    public Turret(boolean redAlliance){
        this.redAlliance = redAlliance;
    }


    double positionKP = 0;

    public double calculateTargetPosition(double x, double y){
        byte whichRow = 0;

        if(!redAlliance){
            whichRow += 2;
        }
        if(x > 72){
            whichRow += 1;
        }


        double dx = hivePosition[whichRow][0] - x;
        double dy = hivePosition[whichRow][1] - y;



        return Math.atan2(dx,dy);
    }




    public double getTurretDegree() {
        double revolutions = TURRET_POLLEN.getCurrentPosition() / cpr;

        return revolutions*360;
    }

    public void runTurretToPosition(double x, double y){
        Controller positionProportional = Controller.proportional(positionKP);

        TURRET_POLLEN.setPower(positionProportional.calculate(calculateTargetPosition(x,y), getTurretDegree()));
    }



}

 */