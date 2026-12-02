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

/** Practical 3: compare scheduling of two small jobs and one large job on one VM. */
public class PraticleQ {
    private static final int VM_MIPS = 1000;
    private static final long[] JOB_LENGTHS = {5000, 5000, 10000};

    public static void main(String[] args) throws Exception {
        List<Cloudlet> timeShared = runSimulation(true);
        List<Cloudlet> spaceShared = runSimulation(false);
        printComparison(timeShared, spaceShared);
    }

    private static List<Cloudlet> runSimulation(boolean timeSharing) throws Exception {
        String policy = timeSharing ? "Time Sharing" : "Space Sharing";
        System.out.println("\n=== " + policy + " ===");

        // Question 1: initialize a fresh simulation, including new entities for each run.
        CloudSim.init(1, Calendar.getInstance(), false);
        createDatacenter();
        DatacenterBroker broker = new DatacenterBroker("Broker");

        // Questions 2 and 4: only the VM's Cloudlet scheduler changes between runs.
        CloudletScheduler scheduler = timeSharing
                ? new CloudletSchedulerTimeShared() : new CloudletSchedulerSpaceShared();
        Vm vm = new Vm(0, broker.getId(), VM_MIPS, 1, 512, 1000, 10000, "Xen", scheduler);
        broker.submitGuestList(List.of(vm));

        List<Cloudlet> jobs = new ArrayList<>();
        for (int id = 0; id < JOB_LENGTHS.length; id++) {
            UtilizationModel full = new UtilizationModelFull();
            Cloudlet job = new Cloudlet(id, JOB_LENGTHS[id], 1, 300, 300, full, full, full);
            job.setUserId(broker.getId());
            job.setGuestId(0);
            jobs.add(job);
        }
        // Submit all jobs together, in the same order (0, 1, 2) for both policies.
        broker.submitCloudletList(jobs);
        CloudSim.startSimulation();
        CloudSim.stopSimulation();

        List<Cloudlet> results = new ArrayList<>(broker.getCloudletReceivedList());
        results.sort(Comparator.comparingInt(Cloudlet::getCloudletId));
        if (results.size() != JOB_LENGTHS.length || results.stream().anyMatch(
                job -> job.getStatus() != Cloudlet.CloudletStatus.SUCCESS)) {
            throw new IllegalStateException("All three jobs must complete successfully.");
        }

        // Questions 3 and 4: record each policy's results in simulation seconds.
        System.out.println("\n" + policy + " results (seconds)");
        System.out.println("Cloudlet ID   Length (MI)   Status    VM ID   Start     Finish    Wait");
        for (Cloudlet job : results) {
            System.out.printf(Locale.US, "%11d   %11d   %-7s   %5d   %7.2f   %7.2f   %7.2f%n",
                    job.getCloudletId(), job.getCloudletLength(), job.getStatus(), job.getGuestId(),
                    job.getExecStartTime(), job.getExecFinishTime(), waitingTime(job));
        }
        return results;
    }

    private static Datacenter createDatacenter() throws Exception {
        List<Pe> cores = new ArrayList<>();
        cores.add(new Pe(new PeProvisionerSimple(VM_MIPS)));
        Host host = new Host(new RamProvisionerSimple(2048), new BwProvisionerSimple(10000),
                1000000, cores, new VmSchedulerTimeShared(cores));
        List<Host> hosts = new ArrayList<>();
        hosts.add(host);
        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "Xen", hosts, 5.5, 3.0, 0.05, 0.001, 0.0);
        return new Datacenter("Datacenter_0", characteristics, new VmAllocationPolicySimple(hosts),
                new LinkedList<Storage>(), 0);
    }

    private static double waitingTime(Cloudlet job) {
        return job.getExecStartTime() - job.getSubmissionTime();
    }

    private static double allFinishedAt(List<Cloudlet> jobs) {
        return jobs.stream().mapToDouble(Cloudlet::getExecFinishTime).max().orElseThrow();
    }

    private static void printComparison(List<Cloudlet> timeShared, List<Cloudlet> spaceShared) {
        System.out.println("\n=== Question 5: Scheduling comparison (seconds) ===");
        System.out.println("Cloudlet   Time start   Time finish   Space start   Space finish");
        for (int id = 0; id < JOB_LENGTHS.length; id++) {
            Cloudlet time = timeShared.get(id);
            Cloudlet space = spaceShared.get(id);
            System.out.printf(Locale.US, "%8d   %10.2f   %11.2f   %11.2f   %12.2f%n",
                    id, time.getExecStartTime(), time.getExecFinishTime(),
                    space.getExecStartTime(), space.getExecFinishTime());
        }
        System.out.printf(Locale.US,
                "%nSpace sharing completes the first short job (Cloudlet 0) earlier: %.2f s vs %.2f s.%n",
                spaceShared.get(0).getExecFinishTime(), timeShared.get(0).getExecFinishTime());
        System.out.println("Time sharing: all three jobs start together; no job waits before starting.");
        System.out.println("The single 1000 MIPS core is initially shared by three jobs (about 333.33 MIPS each).");
        System.out.println("Both short jobs finish after about 15 seconds of processing. The large job then");
        System.out.println("uses the full core for its remaining 5000 MI, taking another 5 seconds.");
        System.out.printf(Locale.US,
                "Space sharing: Cloudlets 1 and 2 wait %.2f s and %.2f s before starting.%n",
                waitingTime(spaceShared.get(1)), waitingTime(spaceShared.get(2)));
        System.out.println("Each job uses the whole core in submission order: 5 s, 5 s, then 10 s.");
        System.out.printf(Locale.US, "All jobs finish at: Time Sharing = %.2f s; Space Sharing = %.2f s.%n",
                allFinishedAt(timeShared), allFinishedAt(spaceShared));
        System.out.println("Both process 20000 MI on the same 1000 MIPS core, requiring about 20 seconds.");
        System.out.println("Absolute simulation times also include the initial VM creation/submission delay.");
    }
}
