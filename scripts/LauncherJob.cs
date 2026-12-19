// The owning PowerShell process keeps the only job handle. Windows closes it
// even on terminal shutdown, so only this launcher's descendants are stopped.
using System;
using System.ComponentModel;
using System.Runtime.InteropServices;

public static class LauncherJob
{
    [StructLayout(LayoutKind.Sequential)]
    struct BasicLimits
    {
        public long ProcessTime, JobTime;
        public uint Flags;
        public UIntPtr MinWorkingSet, MaxWorkingSet;
        public uint ActiveProcesses;
        public UIntPtr Affinity;
        public uint Priority, Scheduling;
    }

    [StructLayout(LayoutKind.Sequential)]
    struct ExtendedLimits
    {
        public BasicLimits Basic;
        public ulong Reads, Writes, Other, ReadBytes, WriteBytes, OtherBytes;
        public UIntPtr ProcessMemory, JobMemory, PeakProcessMemory, PeakJobMemory;
    }

    [DllImport("kernel32.dll", SetLastError=true)]
    static extern IntPtr CreateJobObject(IntPtr attrs, IntPtr name);
    [DllImport("kernel32.dll", SetLastError=true)]
    static extern bool SetInformationJobObject(IntPtr handle, int info, ref ExtendedLimits limits, int length);
    [DllImport("kernel32.dll", SetLastError=true)]
    static extern bool AssignProcessToJobObject(IntPtr handle, IntPtr process);
    [DllImport("kernel32.dll")]
    static extern IntPtr GetCurrentProcess();

    public static void Attach()
    {
        const uint KillOnJobClose = 0x2000;
        const int JobObjectExtendedLimitInformation = 9;
        IntPtr job = CreateJobObject(IntPtr.Zero, IntPtr.Zero);
        ExtendedLimits limits = new ExtendedLimits();
        limits.Basic.Flags = KillOnJobClose;
        if (job == IntPtr.Zero ||
            !SetInformationJobObject(job, JobObjectExtendedLimitInformation, ref limits, Marshal.SizeOf(limits)) ||
            !AssignProcessToJobObject(job, GetCurrentProcess()))
            throw new Win32Exception(Marshal.GetLastWin32Error());
        // Deliberately keep this non-inheritable handle until process exit.
    }
}
