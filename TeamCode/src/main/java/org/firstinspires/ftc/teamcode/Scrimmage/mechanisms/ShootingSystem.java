package org.firstinspires.ftc.teamcode.Scrimmage.mechanisms;

import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.Gamepad;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.teamcode.Scrimmage.BotConstants;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.math.InterpLUT;
import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.OdoInfo;


public class ShootingSystem {
    boolean redAlliance = true;
    FlywheelMechanism flywheel;
    double [][] hivePosition = {
            {60,48}, //red lower
            {60,94}, //red upper
            {60,48}, //blue lower
            {84, 94} // blue upper
    };

    double intakePower, servoPower, transferPower, targetFlywheelVelocity, targetVelocity;

    double [][] flywheelLUT ={
            {0,0}
    };

    InterpLUT interpLUT = new InterpLUT();


    public void setTargetVelocity(double targetVelocity){
        this.targetVelocity = targetVelocity;
    }

    public enum shooterState{
        IDLE,
        SPINNING_UP,
        SHOOTING
    }

    shooterState state = shooterState.IDLE;

    public void setRedAlliance(boolean redAlliance){
        this.redAlliance = redAlliance;
    }

    public double flywheelVelocity(){
        return (flywheel.getCurrentVelocity());
    }

    public void setState(shooterState state){
        this.state = state;
    }

    Hood hood = new Hood();


    public void runShooter(){

        switch (state){


            case IDLE:
                targetFlywheelVelocity = 0;
                transferPower = 0;
                intakePower = 0;
                servoPower = 0;
                break;

            case SPINNING_UP:
                targetFlywheelVelocity = targetVelocity;
                transferPower = 0;
                intakePower = 0;
                servoPower = 0;
                if(Math.abs(targetFlywheelVelocity- flywheelVelocity()) < 50){
                    state = shooterState.SHOOTING;
                }

                break;


            case  SHOOTING:

                targetFlywheelVelocity = targetVelocity;
                transferPower = 1;
                intakePower = 0.5;
                servoPower = 1;
                if(Math.abs(targetFlywheelVelocity - flywheelVelocity()) > 50){
                    state = shooterState.SPINNING_UP;
                }

                break;

        }

    }


    public double calculateDistance(double x, double y){


        byte whichRow = 0;

        if(!redAlliance){
            whichRow += 2;
        }
        if(x > 72){
            whichRow += 1;
        }


        double dx = hivePosition[whichRow][0] - x;
        double dy = hivePosition[whichRow][1] - y;

        return Math.sqrt(dx*dx + dy*dy);
    }


    public void update(Gamepad gamepad, double x, double y){
        hood.setRedAlliance(redAlliance);


        if(gamepad.b){
            targetVelocity = interpLUT.interpolateLUT(flywheelLUT, calculateDistance(x,y));
            hood.runHood(x,y);
        }


        if((gamepad.b || gamepad.a) && state == shooterState.IDLE){
            state = shooterState.SPINNING_UP;
        }
        else if(!(gamepad.b || gamepad.a)){
            state = shooterState.IDLE;
        }


        runShooter();
        flywheel.runPedroFlywheel(0.0015 *100,0.0002 *100,targetFlywheelVelocity, 100);
        //flywheel.runFlywheelController(targetFlywheelVelocity,kV,0,0);

    }

    public void updateAuto(){
        runShooter();
        flywheel.runPedroFlywheel(0.0015 * 100,0.0002 *100,targetFlywheelVelocity,100);
    }

    public double intakePower(){
        return intakePower;
    }

    public double transferPower(){
        return transferPower;
    }

    public double getTargetFlywheelVelocity(){
        return targetFlywheelVelocity;
    }


    public double getTargetVelocity(){
        return targetVelocity;
    }
    public double getServoPower(){
        return  servoPower;
    }

    public shooterState getState(){return state;}





}
