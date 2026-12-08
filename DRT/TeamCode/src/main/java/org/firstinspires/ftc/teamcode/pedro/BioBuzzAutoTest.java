package org.firstinspires.ftc.teamcode.pedro;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.pedropathing.follower.Follower;
import com.qualcomm.robotcore.util.ElapsedTime;
/*import com.pedropathing.util.Timer;*/

@Autonomous(name="BioBuzz Mecanum Autonomous", group="StarterBot")
public class BioBuzzAutoTest extends OpMode {
    /* set up variables for pedropathing*/
    private Follower follower;

    private final ElapsedTime statetimer = new ElapsedTime();
    private final ElapsedTime matchtier = new ElapsedTime();

    public enum PathState{
        //START POSITION, END POSITION
        //DRIVE > MOVEMENT STATE
        //SHOOT > SCORE
    }

    PathState pathState;

    @Override
    public void init(){

    }
    @Override
    public void loop(){

    }

}
