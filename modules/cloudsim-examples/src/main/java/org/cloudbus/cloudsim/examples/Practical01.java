package org.cloudbus.cloudsim.examples;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;

import org.cloudbus.cloudsim.*;
import org.cloudbus.cloudsim.core.CloudSim;
import org.cloudbus.cloudsim.provisioners.BwProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.PeProvisionerSimple;
import org.cloudbus.cloudsim.provisioners.RamProvisionerSimple;

/** Practical 01: one datacenter, one host, one VM and one cloudlet. */
public class Practical01 {
    public static void main(String[] args) throws Exception {
        // Optional arguments: cloudlet length (MI), VM CPU capacity (MIPS).
        if (args.length > 2) {
            throw new IllegalArgumentException("Usage: Practical01 [cloudletLengthMI] [vmMips]");
        }
        long length = args.length > 0 ? Long.parseLong(args[0]) : 400000;
        int vmMips = args.length > 1 ? Integer.parseInt(args[1]) : 1000;
        if (length <= 0 || vmMips <= 0 || vmMips > 1000) {
            throw new IllegalArgumentException(
                    "Cloudlet length must be positive; VM MIPS must be between 1 and 1000 (host capacity).");
        }

        // 1. Initialize the simulation before creating entities.
        CloudSim.init(1, Calendar.getInstance(), false);

        // 2. Create the datacenter and its physical host.
        Datacenter datacenter = createDatacenter();

        // 3. The broker requests a VM and assigns work to it.
        DatacenterBroker broker = new DatacenterBroker("Broker");
        int brokerId = broker.getId();
        int vmId = 0;
        Vm vm = new Vm(vmId, brokerId, vmMips, 1, 512, 1000, 10000,
                "Xen", new CloudletSchedulerTimeShared());
        List<Vm> vms = new ArrayList<>();
        vms.add(vm);
        broker.submitGuestList(vms);

        // 4. Create one CPU task; all utilization models request full use.
        UtilizationModel utilization = new UtilizationModelFull();
        Cloudlet cloudlet = new Cloudlet(0, length, 1, 300, 300,
                utilization, utilization, utilization);
        cloudlet.setUserId(brokerId);
        cloudlet.setGuestId(vmId);
        List<Cloudlet> cloudlets = new ArrayList<>();
        cloudlets.add(cloudlet);
        broker.submitCloudletList(cloudlets);

        System.out.printf(Locale.US,
                "%nCONFIG: Datacenter=%s, Hosts=1, VMs=1, Cloudlets=1, Length=%d MI, VM=%d MIPS%n",
                datacenter.getName(), length, vmMips);

        // 5. Execute the simulation (time here is simulated seconds).
        CloudSim.startSimulation();
        CloudSim.stopSimulation();

        // 6. Print the measured results; fail visibly if the job did not finish.
        List<Cloudlet> completed = broker.getCloudletReceivedList();
        if (completed.size() != 1 || completed.getFirst().getStatus() != Cloudlet.CloudletStatus.SUCCESS) {
            throw new IllegalStateException("Expected one successfully completed cloudlet.");
        }
        System.out.println("\n========== OUTPUT ==========");
        System.out.println("Cloudlet ID  STATUS   Datacenter ID  VM ID  Time(s)  Start(s)  Finish(s)");
        for (Cloudlet result : completed) {
            System.out.printf(Locale.US, "%11d  %-7s  %13d  %5d  %7.2f  %8.2f  %9.2f%n",
                    result.getCloudletId(), result.getStatus(), result.getResourceId(),
                    result.getGuestId(), result.getActualCPUTime(),
                    result.getExecStartTime(), result.getExecFinishTime());
        }
        System.out.printf(Locale.US, "Simple estimate: length / VM MIPS = %.2f simulated seconds%n",
                (double) length / vmMips);
    }

    private static Datacenter createDatacenter() throws Exception {
        // Host CPU stays at 1000 MIPS for both experiments.
        List<Pe> cpus = new ArrayList<>();
        cpus.add(new Pe(new PeProvisionerSimple(1000)));
        Host host = new Host(new RamProvisionerSimple(2048),
                new BwProvisionerSimple(10000), 1000000, cpus,
                new VmSchedulerTimeShared(cpus));
        List<Host> hosts = new ArrayList<>();
        hosts.add(host);

        DatacenterCharacteristics characteristics = new DatacenterCharacteristics(
                "x86", "Linux", "Xen", hosts, 5.5, 3.0, 0.05, 0.001, 0.0);
        return new Datacenter("Datacenter_0", characteristics,
                new VmAllocationPolicySimple(hosts), new LinkedList<Storage>(), 0);
    }
}
