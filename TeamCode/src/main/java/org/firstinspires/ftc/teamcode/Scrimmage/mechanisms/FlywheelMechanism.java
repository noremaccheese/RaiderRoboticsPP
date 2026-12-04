package org.firstinspires.ftc.teamcode.Scrimmage.mechanisms;


import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.FLYWHEEL1;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.FLYWHEEL2;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.FLYWHEEL_CPR;
import static org.firstinspires.ftc.teamcode.Scrimmage.BotConstants.MAX_FLYWHEEL_RPM;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.HelperFunctions.convertRPMToPower;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.HelperFunctions.convertToCPR;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.HelperFunctions.convertToRPM;

import com.pedropathing.controllers.Controller;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.Range;

import org.firstinspires.ftc.teamcode.Scrimmage.BotConstants;

public class FlywheelMechanism {
    BotConstants constants = new BotConstants();
    double normalizedVelocity;



    private double feedforward(double kV, double kS){
        return kV * normalizedVelocity + kS * Math.signum(normalizedVelocity);
    }

    private double proportional(double kP){
        return kP *  (normalizedVelocity - convertRPMToPower(
                convertToRPM(
                        FLYWHEEL1.getVelocity(),
                        FLYWHEEL_CPR),
                MAX_FLYWHEEL_RPM));
    }

    private double flywheelController(double kV, double kS, double kP){
        return feedforward(kV,kS) + proportional(kP);
    }

    public void runFlywheelController(double targetVelocity, double kV, double kS, double kP){
        normalizedVelocity = convertRPMToPower(targetVelocity,MAX_FLYWHEEL_RPM);
        double flywheelPower = flywheelController(kV,kS,kP);
        runFlywheelToPower(flywheelPower);
    }

    public void runFlywheelToPower(double targetPower){
        FLYWHEEL1.setPower(Range.clip(targetPower, -1,1));
        FLYWHEEL2.setPower(Range.clip(targetPower, -1,1));
    }

    public void runFlywheelToVelocity(double targetVelocity){
        targetVelocity = convertToCPR(targetVelocity,FLYWHEEL_CPR);
        FLYWHEEL1.setVelocity(targetVelocity);
        FLYWHEEL2.setVelocity(targetVelocity);
    }

    public void runFlywheelPIDF(double kP, double f, double targetVelocity){
        PIDFCoefficients PIDF = new PIDFCoefficients(kP,0,0,f);
        FLYWHEEL1.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, PIDF);
        FLYWHEEL2.setPIDFCoefficients(DcMotorEx.RunMode.RUN_USING_ENCODER, PIDF);


        FLYWHEEL1.setVelocity(convertToCPR(targetVelocity,FLYWHEEL_CPR));
        FLYWHEEL2.setVelocity(convertToCPR(targetVelocity,FLYWHEEL_CPR));
    }

    public double getCurrentVelocity(){
        return convertToRPM(FLYWHEEL1.getVelocity(), FLYWHEEL_CPR);
    }

    public void runPedroFlywheel(double kP, double kV, double target, double scalar){ //kP 0.0015 kV 0.0002
        Controller proportional = Controller.proportional(kP);
        Controller ff = Controller.proportionalFeedforward(kV);
        Controller finalController = Controller.sum(proportional, ff);
        finalController.times(scalar);



        runFlywheelToPower(finalController.calculate(target,target- getCurrentVelocity()));
    }




}
