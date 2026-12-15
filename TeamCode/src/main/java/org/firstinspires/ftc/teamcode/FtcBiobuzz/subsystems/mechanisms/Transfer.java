package org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms;

import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_MOTOR;
import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.TRANSFER_SERVO;

import com.pedropathing.ivy.CommandBuilder;
import com.pedropathing.ivy.commands.Commands;

public class Transfer {

    double transferPower = 0;
    double servoPower = 0;
    boolean slow = false;

    public void transferIn(){
        transferPower = 1;
        servoPower = 1;
    }

    public void transferOff(){
        transferPower = 0;
        servoPower = 0;
    }

    public void transferOut(){
        transferPower = -1;
        servoPower = -1;
    }

    public void transferIdle(){
        transferPower = 0.5;
        servoPower = 0;
    }

    public void switchTransferSpeed(){
        slow = !slow;
    }

    public void transferSlow(){
        slow = true;
    }

    public void transferFast(){
        slow = false;
    }


    public CommandBuilder in(){
        return Commands.instant(this::transferIn);
    }

    public CommandBuilder off() {
        return Commands.instant(this::transferOff);
    }

    public CommandBuilder out() {
        return Commands.instant(this::transferOut);
    }

    public CommandBuilder idle() {
        return Commands.instant(this::transferIdle);
    }

    public CommandBuilder switchSpeed(){
        return Commands.instant(this::switchTransferSpeed);
    }

    public CommandBuilder slow(){
        return Commands.instant(this::transferSlow);
    }

    public CommandBuilder fast(){
        return Commands.instant(this::transferFast);
    }


    public void periodic(){
        if(slow){
            TRANSFER_MOTOR.setPower(transferPower * 0.5);
            TRANSFER_SERVO.setPower(servoPower * 0.5);
        }
        else {
            TRANSFER_MOTOR.setPower(transferPower);
            TRANSFER_SERVO.setPower(servoPower);
        }

    }





}
