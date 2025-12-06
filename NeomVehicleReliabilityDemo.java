import java.util.Random;

public class NeomVehicleReliabilityDemo {

    public static void main(String[] args) {
        System.out.println("=== NEOM Autonomous Vehicle Reliability Demo ===");

        double[] rawSensorValues = { 10.0, 250.5, -5.0, 400.0, 50.0 };
        System.out.println("\n[1] Safe Sensor Reading");
        for (double raw : rawSensorValues) {
            double safe = SensorUtils.readSensor(raw);
            System.out.println("Raw: " + raw + "  ->  Safe: " + safe);
        }

        System.out.println("\n[2] CPU Failover");
        boolean primaryHealthy = true;
        System.out.println("Primary healthy=" + primaryHealthy + " -> Using: " +
                CpuSelector.chooseCpu(primaryHealthy));

        primaryHealthy = false;
        System.out.println("Primary healthy=" + primaryHealthy + " -> Using: " +
                CpuSelector.chooseCpu(primaryHealthy));

        System.out.println("\n[3] Cloud Update with Fallback");
        CloudServiceClient cloudClient = new CloudServiceClient();
        for (int i = 0; i < 5; i++) {
            System.out.println("Decision " + (i + 1) + ": " + cloudClient.getCloudUpdate());
        }

        System.out.println("\n[4] Heartbeat / Restart");
        HeartbeatMonitor monitor = new HeartbeatMonitor(3);
        boolean[] heartbeatResults = { true, false, false, false, true };

        for (int i = 0; i < heartbeatResults.length; i++) {
            boolean ok = heartbeatResults[i];
            monitor.recordHeartbeat(ok);

            System.out.println("Heartbeat " + (i + 1) +
                    " ok=" + ok + " | failuresInRow=" + monitor.getConsecutiveFailures());

            if (monitor.shouldRestart()) {
                System.out.println(">> Restart triggered\n");
                monitor.restart();
            }
        }

        System.out.println("\n=== Demo Finished ===");
    }
}

class SensorUtils {
    public static final double MAX_RANGE = 300.0;
    public static final double MIN_RANGE = 0.0;
    public static final double SAFE_FALLBACK = 300.0;

    public static double readSensor(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value))
            return SAFE_FALLBACK;
        if (value < MIN_RANGE || value > MAX_RANGE)
            return SAFE_FALLBACK;
        return value;
    }
}

class CpuSelector {
    public static final String PRIMARY = "PRIMARY_CPU";
    public static final String BACKUP = "BACKUP_CPU";

    public static String chooseCpu(boolean primaryOk) {
        return primaryOk ? PRIMARY : BACKUP;
    }
}

class CloudServiceClient {

    private static final int MAX_RETRIES = 2;
    private static final String LOCAL_DECISION = "LOCAL_SAFE_MODE";
    private static final String CLOUD_DECISION = "CLOUD_ROUTE_UPDATE";

    private final Random random = new Random();

    public String getCloudUpdate() {
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return callCloudOnce();
            } catch (CloudTimeoutException e) {
                System.out.println("[Timeout] Attempt " + attempt);
            }
        }
        return LOCAL_DECISION;
    }

    private String callCloudOnce() throws CloudTimeoutException {
        if (random.nextDouble() < 0.4)
            throw new CloudTimeoutException("Timeout");
        return CLOUD_DECISION;
    }
}

class CloudTimeoutException extends Exception {
    public CloudTimeoutException(String msg) {
        super(msg);
    }
}

class HeartbeatMonitor {

    private final int maxFailures;
    private int failures;

    public HeartbeatMonitor(int maxFailures) {
        this.maxFailures = maxFailures;
    }

    public void recordHeartbeat(boolean ok) {
        if (ok)
            failures = 0;
        else
            failures++;
    }

    public boolean shouldRestart() {
        return failures >= maxFailures;
    }

    public int getConsecutiveFailures() {
        return failures;
    }

    public void restart() {
        failures = 0;
    }
}