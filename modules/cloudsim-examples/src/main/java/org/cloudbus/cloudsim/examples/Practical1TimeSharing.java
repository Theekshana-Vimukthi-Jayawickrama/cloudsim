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

/** Practical 1: two students share one VM CPU using time sharing. */
public class Practical1TimeSharing {

    public static void main(String[] args) throws Exception {
        List<Cloudlet> original = runSimulation(10000);
        List<Cloudlet> longer = runSimulation(20000);

        System.out.println("\nComparison (simulation seconds)");
        System.out.println("Cloudlet   Original finish   New finish");
        for (int i = 0; i < original.size(); i++) {
            System.out.printf(Locale.US, "%8d   %15.2f   %10.2f%n",
                    original.get(i).getCloudletId(), original.get(i).getExecFinishTime(),
                    longer.get(i).getExecFinishTime());
        }
        System.out.println("Both tasks run together and share the 1000 MIPS CPU equally.");
        System.out.println("Each receives about 500 MIPS: 10000 MI takes about 20 seconds;");
        System.out.println("20000 MI takes about 40 seconds. Doubling both lengths doubles execution duration.");
        System.out.println("Absolute finish times also include the initial VM creation/submission delay.");
    }

    private static List<Cloudlet> runSimulation(long length) throws Exception {
        System.out.printf("%n=== Time Sharing: both Cloudlets = %d MI ===%n", length);

        // Questions 1 and 2: one user, one datacenter, one broker and VM 0.
        CloudSim.init(1, Calendar.getInstance(), false);
        createDatacenter();
        DatacenterBroker broker = new DatacenterBroker("Broker");
        Vm vm = new Vm(0, broker.getId(), 1000, 1, 512, 1000, 10000,
                "Xen", new CloudletSchedulerTimeShared());
        broker.submitGuestList(List.of(vm));

        // Question 3: submit both tasks together, bound to the same VM.
        List<Cloudlet> tasks = new ArrayList<>();
        for (int id = 0; id < 2; id++) {
            UtilizationModel full = new UtilizationModelFull();
            Cloudlet task = new Cloudlet(id, length, 1, 300, 300, full, full, full);
            task.setUserId(broker.getId());
            task.setGuestId(0);
            tasks.add(task);
        }
        broker.submitCloudletList(tasks);

        // Question 4: execute the simulation and record results.
        CloudSim.startSimulation();
        CloudSim.stopSimulation();
        List<Cloudlet> results = new ArrayList<>(broker.getCloudletReceivedList());
        results.sort(Comparator.comparingInt(Cloudlet::getCloudletId));
        if (results.size() != 2 || results.stream().anyMatch(
                task -> task.getStatus() != Cloudlet.CloudletStatus.SUCCESS)) {
            throw new IllegalStateException("Both Cloudlets must complete successfully.");
        }
        System.out.println("\nCloudlet ID   Status    VM ID   Start (s)   Finish (s)");
        for (Cloudlet task : results) {
            System.out.printf(Locale.US, "%11d   %-7s   %5d   %9.2f   %10.2f%n",
                    task.getCloudletId(), task.getStatus(), task.getGuestId(),
                    task.getExecStartTime(), task.getExecFinishTime());
        }
        return results;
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
