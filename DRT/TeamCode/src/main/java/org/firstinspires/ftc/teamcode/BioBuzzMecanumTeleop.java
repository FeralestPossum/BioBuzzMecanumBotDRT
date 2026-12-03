/*   MIT License
 *   Copyright (c) [2026] [Base 10 Assets, LLC]
 *
 *   Permission is hereby granted, free of charge, to any person obtaining a copy
 *   of this software and associated documentation files (the "Software"), to deal
 *   in the Software without restriction, including without limitation the rights
 *   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *   copies of the Software, and to permit persons to whom the Software is
 *   furnished to do so, subject to the following conditions:

 *   The above copyright notice and this permission notice shall be included in all
 *   copies or substantial portions of the Software.

 *   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *   SOFTWARE.
 */

package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;

import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.Servo;

/*
 * This file includes a teleop (driver-controlled) OpMode adapted from the goBILDA StarterBot
 * for a 4-motor Mecanum drivetrain for the 2026-2027 FIRST Tech Challenge.
 *
 * Controls (Gamepad 1):
 *   - Left Stick Y:  Drive forward / backward
 *   - Left Stick X:  Strafe left / right
 *   - Right Stick X: Rotate left / right
 *   - Right Trigger: Intake in (proportional)
 *   - Left Trigger:  Intake reverse (proportional)
 *   - Right Bumper:  Spin up launcher and feed with windmill servo once at target speed
 *   - A / B Buttons: Move stickServo between retracted (A) and extended (B) positions
 *
 * Note: A Mecanum drive must display an "X" roller pattern when viewed from above.
 * Required Robot Controller hardware config names:
 *   Motors: "leftFrontDrive", "leftBackDrive", "rightFrontDrive", "rightBackDrive",
 *           "intake", "launcher"
 *   Servos: "leftIntakeServo", "stickServo", "windmillServo"
 */

@TeleOp(name = "BioBuzz Mecanum Teleop", group = "StarterBot")
//@Disabled
public class BioBuzzMecanumTeleop extends OpMode {

    // Declare OpMode members.
    private DcMotor leftFrontDrive = null;
    private DcMotor leftBackDrive = null;
    private DcMotor rightFrontDrive = null;
    private DcMotor rightBackDrive = null;
    private DcMotorEx launcher = null;
    private DcMotor intake = null;
    private CRServo leftIntakeServo = null;
    private Servo stickServo = null;
    private CRServo windmillServo = null;

    /*
     * Launcher target and minimum feed velocities in encoder ticks per second.
     */
    public final int LAUNCHER_TARGET_VELOCITY = 1250;
    public final int LAUNCHER_MIN_VELOCITY = 1200;

    /*
     * Target positions (0.0 to 1.0) for stickServo. Adjust these to match your physical limits.
     */
    public static final double STICK_RETRACTED_POS = 0.0;
    public static final double STICK_EXTENDED_POS = 0.5;

    // Drive power variables stored on the class so loop() can report them in telemetry.
    double leftFrontPower;
    double rightFrontPower;
    double leftBackPower;
    double rightBackPower;

    // Intake power variable shared between trigger input and launch().
    double intakePower;

    // Current target position for stickServo.
    double stickServoPos = STICK_RETRACTED_POS;

    /*
     * Code to run ONCE when the driver hits INIT
     */
    @Override
    public void init() {
        leftFrontDrive = hardwareMap.get(DcMotor.class, "leftFrontDrive");
        leftBackDrive = hardwareMap.get(DcMotor.class, "leftBackDrive");
        rightFrontDrive = hardwareMap.get(DcMotor.class, "rightFrontDrive");
        rightBackDrive = hardwareMap.get(DcMotor.class, "rightBackDrive");

        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServo.class, "windmillServo");
        leftIntakeServo = hardwareMap.get(CRServo.class, "leftIntakeServo");
        stickServo = hardwareMap.get(Servo.class, "stickServo");

        /*
         * Most robots need one side reversed because the motors face opposite directions.
         * Standard direct-drive mecanum chassis typically reverse the left motors; if your
         * drivetrain uses bevel gears or moves backward when pushing the left stick forward,
         * flip FORWARD <-> REVERSE for the affected wheel(s).
         */
        leftFrontDrive.setDirection(DcMotor.Direction.REVERSE);
        leftBackDrive.setDirection(DcMotor.Direction.REVERSE);
        rightFrontDrive.setDirection(DcMotor.Direction.FORWARD);
        rightBackDrive.setDirection(DcMotor.Direction.FORWARD);

        /*
         * Enable BRAKE mode so the robot stops crisply and resists drifting when controls are released.
         */
        leftFrontDrive.setZeroPowerBehavior(BRAKE);
        leftBackDrive.setZeroPowerBehavior(BRAKE);
        rightFrontDrive.setZeroPowerBehavior(BRAKE);
        rightBackDrive.setZeroPowerBehavior(BRAKE);
        intake.setZeroPowerBehavior(BRAKE);

        launcher.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        launcher.setPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

        leftIntakeServo.setPower(0);
        windmillServo.setPower(0);
        stickServoPos = STICK_RETRACTED_POS;
        stickServo.setPosition(stickServoPos);

        windmillServo.setDirection(DcMotorSimple.Direction.REVERSE);

        telemetry.addData("Status", "Initialized");
    }

    @Override
    public void init_loop() {
    }

    @Override
    public void start() {
    }

    /*
     * Code to run REPEATEDLY after the driver hits START but before they hit STOP
     */
    @Override
    public void loop() {
        mecanumDrive(-gamepad1.left_stick_y, gamepad1.left_stick_x, gamepad1.right_stick_x);

        intakePower = gamepad1.right_trigger - gamepad1.left_trigger;

        if (gamepad1.a) {
            stickServoPos = STICK_RETRACTED_POS;
        } else if (gamepad1.b) {
            stickServoPos = STICK_EXTENDED_POS;
        }

        launch();

        intake.setPower(intakePower);
        leftIntakeServo.setPower(intakePower);
        stickServo.setPosition(stickServoPos);

        telemetry.addData("Front L/R", "%.2f, %.2f", leftFrontPower, rightFrontPower);
        telemetry.addData("Back  L/R", "%.2f, %.2f", leftBackPower, rightBackPower);
        telemetry.addData("Intake Power", "%.2f", intakePower);
        telemetry.addData("Stick Servo Pos", "%.2f", stickServoPos);
        telemetry.addData("Launcher Vel", "%.0f", launcher.getVelocity());
    }

    @Override
    public void stop() {
    }

    void mecanumDrive(double forward, double strafe, double rotate) {
        leftFrontPower = forward + strafe + rotate;
        rightFrontPower = forward - strafe - rotate;
        leftBackPower = forward - strafe + rotate;
        rightBackPower = forward + strafe - rotate;

        // Normalize wheel powers so none exceed [-1.0, 1.0] while preserving movement ratios.
        double max = Math.max(Math.abs(leftFrontPower), Math.abs(rightFrontPower));
        max = Math.max(max, Math.abs(leftBackPower));
        max = Math.max(max, Math.abs(rightBackPower));

        if (max > 1.0) {
            leftFrontPower /= max;
            rightFrontPower /= max;
            leftBackPower /= max;
            rightBackPower /= max;
        }

        leftFrontDrive.setPower(leftFrontPower);
        rightFrontDrive.setPower(rightFrontPower);
        leftBackDrive.setPower(leftBackPower);
        rightBackDrive.setPower(rightBackPower);
    }

    void launch() {
        if (gamepad1.right_bumper) {
            launcher.setVelocity(LAUNCHER_TARGET_VELOCITY);
        } else {
            launcher.setVelocity(0);
        }

        if (gamepad1.right_bumper && launcher.getVelocity() > LAUNCHER_MIN_VELOCITY) {
            windmillServo.setPower(1);
        } else {
            windmillServo.setPower(0.0);
        }
    }
}
