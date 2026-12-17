# Adds a page file on the spare disk of a GitHub runner, without a reboot.
# Release builds of the client need more memory than the 16 GB of the runner.
param([string]$Path = 'D:\own_pagefile.sys', [long]$SizeGB = 24)

Add-Type -TypeDefinition @'
using System;
using System.Runtime.InteropServices;
public static class OwnPageFile {
	[StructLayout(LayoutKind.Sequential)]
	struct UnicodeString {
		public ushort Length;
		public ushort MaximumLength;
		public IntPtr Buffer;
	}
	[DllImport("ntdll.dll")]
	static extern int RtlAdjustPrivilege(int privilege, bool enable, bool thread, out bool previous);
	[DllImport("ntdll.dll")]
	static extern int NtCreatePagingFile(ref UnicodeString name, ref long min, ref long max, int priority);
	public static int Create(string path, long size) {
		const int SeCreatePagefilePrivilege = 15;
		bool previous;
		int status = RtlAdjustPrivilege(SeCreatePagefilePrivilege, true, false, out previous);
		if (status != 0) return status;
		string full = @"\??\" + path;
		UnicodeString name = new UnicodeString();
		name.Length = (ushort)(full.Length * 2);
		name.MaximumLength = (ushort)(full.Length * 2 + 2);
		name.Buffer = Marshal.StringToHGlobalUni(full);
		try {
			return NtCreatePagingFile(ref name, ref size, ref size, 0);
		} finally {
			Marshal.FreeHGlobal(name.Buffer);
		}
	}
}
'@

$status = [OwnPageFile]::Create($Path, $SizeGB * 1GB)
if ($status -ne 0) {
	Write-Host ('::warning::No extra page file, NTSTATUS 0x{0:X8}' -f $status)
}
$os = Get-CimInstance Win32_OperatingSystem
'{0:N1} GB of memory with page files' -f ($os.TotalVirtualMemorySize / 1MB)
exit 0
