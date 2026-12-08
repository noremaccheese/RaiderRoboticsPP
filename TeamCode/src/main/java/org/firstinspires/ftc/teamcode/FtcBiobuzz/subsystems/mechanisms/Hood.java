package org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms;

import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.HOOD_POLLEN;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.math.InterpLUT;


public class Hood {
    double hoodAngle = 70; //start angle
    boolean redAlliance = true;
    InterpLUT interpLUT = new InterpLUT();

    public void setRedAlliance(boolean redAlliance){
        this.redAlliance = redAlliance;
    }



    double [][] hivePosition = {
            {48,60}, //red lower
            {48,84}, //red upper
            {96,60}, //blue lower
            {96,84} // blue upper
    };

    double [][] hoodLUT = {
                    {0,70}
            };




    public void setHoodAngle(double hoodAngle){
        this.hoodAngle = hoodAngle;
    }


    public void runHood(double x, double y){
        byte whichRow = 0;

        if(!redAlliance){
            whichRow += 2;
        }
        if(x > 72){
            whichRow += 1;
        }


        double dx = hivePosition[whichRow][0] - x;
        double dy = hivePosition[whichRow][1] - y;

        double distance = Math.sqrt(dx*dx + dy*dy);

        hoodAngle = interpLUT.interpolateLUT(hoodLUT, distance);


        HOOD_POLLEN.setPosition(hoodAngle);
    }

}
