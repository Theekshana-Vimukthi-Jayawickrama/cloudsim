package org.cloudbus.cloudsim.examples;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

/** Practical 2: two reports use one VM core exclusively, one after the other. */
public class Practical2SpaceSharing {

    public static void main(String[] args) throws Exception {
        List<Cloudlet> original = runSimulation(10000);
        List<Cloudlet> longer = runSimulation(20000);
        Cloudlet originalSecond = original.get(1);
        Cloudlet longerSecond = longer.get(1);
        double originalWait = waitingTime(originalSecond);
        double longerWait = waitingTime(longerSecond);

        System.out.println("\nComparison (simulation seconds)");
        System.out.printf(Locale.US, "Original second report: Cloudlet %d, waiting time = %.2f s%n",
                originalSecond.getCloudletId(), originalWait);
        System.out.printf(Locale.US, "Modified second report: Cloudlet %d, waiting time = %.2f s%n",
                longerSecond.getCloudletId(), longerWait);
        System.out.printf(Locale.US, "Waiting time increased by %.2f s.%n", longerWait - originalWait);
        System.out.println("Cloudlet 0 runs first and uses the whole 1000 MIPS core.");
        System.out.println("Cloudlet 1 waits until it finishes. Increasing only Cloudlet 0 from");
        System.out.println("10000 MI to 20000 MI increases that wait from about 10 to 20 seconds.");
    }

    private static List<Cloudlet> runSimulation(long firstLength) throws Exception {
        System.out.printf("%n=== Space Sharing: Cloudlet 0 = %d MI; Cloudlet 1 = 10000 MI ===%n",
                firstLength);

        // Questions 1 and 2: host scheduling stays time shared; task scheduling is space shared.
        CloudSim.init(1, Calendar.getInstance(), false);
        createDatacenter();
        DatacenterBroker broker = new DatacenterBroker("Broker");
        Vm vm = new Vm(0, broker.getId(), 1000, 1, 512, 1000, 10000,
                "Xen", new CloudletSchedulerSpaceShared());
        broker.submitGuestList(List.of(vm));

        // Question 3: submit reports in order, together, to VM 0.
        List<Cloudlet> tasks = new ArrayList<>();
        for (int id = 0; id < 2; id++) {
            UtilizationModel full = new UtilizationModelFull();
            long length = id == 0 ? firstLength : 10000;
            Cloudlet report = new Cloudlet(id, length, 1, 300, 300, full, full, full);
            report.setUserId(broker.getId());
            report.setGuestId(0);
            tasks.add(report);
        }
        broker.submitCloudletList(tasks);

        CloudSim.startSimulation();
        CloudSim.stopSimulation();
        List<Cloudlet> results = new ArrayList<>(broker.getCloudletReceivedList());
        results.sort(Comparator.comparingDouble(Cloudlet::getExecStartTime)
                .thenComparingInt(Cloudlet::getCloudletId));
        if (results.size() != 2 || results.stream().anyMatch(
                task -> task.getStatus() != Cloudlet.CloudletStatus.SUCCESS)) {
            throw new IllegalStateException("Both reports must complete successfully.");
        }

        // Questions 4 and 5: show submission time and the actual waiting-time calculation.
        System.out.println("\nCloudlet ID   Status    VM ID   Submitted (s)   Start (s)   Finish (s)   Wait (s)");
        for (Cloudlet report : results) {
            System.out.printf(Locale.US, "%11d   %-7s   %5d   %13.2f   %9.2f   %10.2f   %8.2f%n",
                    report.getCloudletId(), report.getStatus(), report.getGuestId(),
                    report.getSubmissionTime(), report.getExecStartTime(), report.getExecFinishTime(),
                    waitingTime(report));
        }
        Cloudlet second = results.get(1);
        System.out.printf(Locale.US, "Second report: Cloudlet %d. Waiting time = %.2f - %.2f = %.2f s%n",
                second.getCloudletId(), second.getExecStartTime(), second.getSubmissionTime(),
                waitingTime(second));
        return results;
    }

    private static double waitingTime(Cloudlet report) {
        // Arrival at the datacenter/VM, not the pre-simulation broker list submission (time 0).
        return report.getExecStartTime() - report.getSubmissionTime();
    }

    private static Datacenter createDatacenter() throws Exception {
        List<Pe> cores = new ArrayList<>();
        cores.add(new Pe(new PeProvisionerSimple(1000)));
        Host host = new Host(new RamProvisionerSimple(2048),
                new BwProvisionerSimple(10000), 1000000, cores,
                new VmSchedulerTimeShared(cores));
        List<Host> hosts = new ArrayList<>();
        hosts.add(host);
        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "Xen", hosts, 5.5, 3.0, 0.05, 0.001, 0.0);
        return new Datacenter("Datacenter_0", characteristics,
                new VmAllocationPolicySimple(hosts), new LinkedList<Storage>(), 0);
    }
}
