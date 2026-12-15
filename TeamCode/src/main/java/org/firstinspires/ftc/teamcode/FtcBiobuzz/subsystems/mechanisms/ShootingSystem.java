package org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms;

import com.pedropathing.ivy.Command;
import com.pedropathing.ivy.Scheduler;
import com.pedropathing.ivy.commands.Commands;

import org.firstinspires.ftc.teamcode.FtcBiobuzz.util.math.InterpLUT;


public class ShootingSystem {
    boolean flywheelOn = false;
    boolean redAlliance = true;
    Intake intake = new Intake();
    Transfer transfer = new Transfer();
    FlywheelMechanism flywheel = new FlywheelMechanism();
    double [][] hivePosition = {
            {60,48}, //red lower
            {60,94}, //red upper
            {60,48}, //blue lower
            {84, 94} // blue upper
    };

    double targetFlywheelVelocity, targetVelocity = 3000;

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




    public void runShooter(){

        switch (state){


            case IDLE:
                targetFlywheelVelocity = 0;
                Scheduler.schedule(intake.off(), transfer.off());
                break;

            case SPINNING_UP:
                targetFlywheelVelocity = targetVelocity;
                Scheduler.schedule(intake.off(), transfer.off());
                if(Math.abs(targetFlywheelVelocity - flywheelVelocity()) < 50 ){
                    state = shooterState.SHOOTING;
                }

                break;


            case SHOOTING:

                targetFlywheelVelocity = targetVelocity;
                Scheduler.schedule(intake.in(),intake.slow(), transfer.in(), transfer.fast());
                if( Math.abs(targetFlywheelVelocity - flywheelVelocity()) > 50){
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


    public Command on(){
        return Commands.instant(() -> flywheelOn = true);
    }

    public Command off(){
        return Commands.instant(() -> flywheelOn = false);
    }






    public void periodic(){

        if(flywheelOn && (state == shooterState.IDLE)){
            state = shooterState.SPINNING_UP;
        }
        else if(!flywheelOn) {
            state = shooterState.IDLE;
        }

        flywheel.runPedroFlywheel(0.0002,0.0002,targetFlywheelVelocity);
        runShooter();

    }







    public double getTargetFlywheelVelocity(){
        return targetFlywheelVelocity;
    }


    public double getTargetVelocity(){
        return targetVelocity;
    }


    public shooterState getState(){return state;}


    public double getCurFlywheelVelocity(){
        return flywheel.getCurrentVelocity();
    }



}
