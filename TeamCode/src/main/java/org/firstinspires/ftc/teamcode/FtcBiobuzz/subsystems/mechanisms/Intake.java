package org.firstinspires.ftc.teamcode.FtcBiobuzz.subsystems.mechanisms;

import static org.firstinspires.ftc.teamcode.FtcBiobuzz.util.BotConstants.INTAKE;


import com.pedropathing.ivy.CommandBuilder;
import com.pedropathing.ivy.commands.Commands;

public class Intake {

    double intakePower = 0;

    boolean slow = false;

    public void intakeIn(){
        intakePower = 1;
    }

    public void intakeOff(){
        intakePower = 0;
    }

    public void intakeOut(){
        intakePower = -1;
    }

    public void switchIntakeSpeed(){
        slow = !slow;
    }

    public void intakeSlow(){
        slow = true;
    }

    public void intakeFast(){
        slow = false;
    }



    public CommandBuilder in(){
        return Commands.instant(this::intakeIn);
    }

    public CommandBuilder off(){
        return Commands.instant(this::intakeOff);
    }

    public CommandBuilder out(){
        return Commands.instant(this::intakeOut);
    }

    public CommandBuilder switchSpeed(){
        return Commands.instant(this::switchIntakeSpeed);
    }

    public CommandBuilder slow(){
        return Commands.instant(this::intakeSlow);
    }

    public CommandBuilder fast(){
        return Commands.instant(this::intakeFast);
    }



    public void periodic(){
        if(slow){
            INTAKE.setPower(intakePower * 0.5);
        }
        else {
            INTAKE.setPower(intakePower);
        }

    }
}
