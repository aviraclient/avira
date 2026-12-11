package avira.emotes;

public final class Pose {

    public static final int FIELDS = 29;

    public float headX, headY, headZ;
    public float bodyX, bodyY, bodyZ;
    public float rightArmX, rightArmY, rightArmZ;
    public float leftArmX, leftArmY, leftArmZ;
    public float rightLegX, rightLegY, rightLegZ;
    public float leftLegX, leftLegY, leftLegZ;
    public float rootX, rootY, rootYaw, lean, tilt, roll, pivot;
    public float rightArmBend, leftArmBend, rightLegBend, leftLegBend;

    public void reset() {
        headX = headY = headZ = 0f;
        bodyX = bodyY = bodyZ = 0f;
        rightArmX = rightArmY = 0f;
        rightArmZ = 3f;
        leftArmX = leftArmY = 0f;
        leftArmZ = -3f;
        rightLegX = rightLegY = rightLegZ = 0f;
        leftLegX = leftLegY = leftLegZ = 0f;
        rootX = rootY = rootYaw = lean = tilt = roll = 0f;
        pivot = 12f;
        rightArmBend = leftArmBend = rightLegBend = leftLegBend = 0f;
    }

    public void arms(float x, float y, float z) {
        rightArmX = x;
        rightArmY = y;
        rightArmZ = z;
        leftArmX = x;
        leftArmY = -y;
        leftArmZ = -z;
    }

    public void legs(float x, float y, float z) {
        rightLegX = x;
        rightLegY = y;
        rightLegZ = z;
        leftLegX = x;
        leftLegY = -y;
        leftLegZ = -z;
    }

    public void write(float[] out) {
        float[] v = { headX, headY, headZ, bodyX, bodyY, bodyZ, rightArmX, rightArmY, rightArmZ, leftArmX, leftArmY, leftArmZ,
                rightLegX, rightLegY, rightLegZ, leftLegX, leftLegY, leftLegZ, rootX, rootY, rootYaw, lean, tilt, roll, pivot,
                rightArmBend, leftArmBend, rightLegBend, leftLegBend };
        System.arraycopy(v, 0, out, 0, FIELDS);
    }

    public void read(float[] in) {
        headX = in[0];
        headY = in[1];
        headZ = in[2];
        bodyX = in[3];
        bodyY = in[4];
        bodyZ = in[5];
        rightArmX = in[6];
        rightArmY = in[7];
        rightArmZ = in[8];
        leftArmX = in[9];
        leftArmY = in[10];
        leftArmZ = in[11];
        rightLegX = in[12];
        rightLegY = in[13];
        rightLegZ = in[14];
        leftLegX = in[15];
        leftLegY = in[16];
        leftLegZ = in[17];
        rootX = in[18];
        rootY = in[19];
        rootYaw = in[20];
        lean = in[21];
        tilt = in[22];
        roll = in[23];
        pivot = in[24];
        rightArmBend = in[25];
        leftArmBend = in[26];
        rightLegBend = in[27];
        leftLegBend = in[28];
    }

    public void bendArms(float bend) {
        rightArmBend = bend;
        leftArmBend = bend;
    }

    public void crouch(float amount) {
        rightLegX -= amount / 2f;
        leftLegX -= amount / 2f;
        rightLegBend += amount;
        leftLegBend += amount;
        lean += amount / 7f;
    }

    public float footDrop() {
        float right = 6f * cos(rightLegX) + 6f * cos(rightLegX + rightLegBend);
        float left = 6f * cos(leftLegX) + 6f * cos(leftLegX + leftLegBend);
        return Math.max(0f, 12f - Math.max(right, left));
    }

    private static float cos(float degrees) {
        return (float) Math.cos(Math.toRadians(degrees));
    }

    public void bendLegs(float bend) {
        rightLegBend = bend;
        leftLegBend = bend;
    }
}
