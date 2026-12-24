import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import {
  checkInCurrentEmployee,
  checkOutCurrentEmployee,
  startCurrentEmployeeBreak,
  endCurrentEmployeeBreak,
  approveAttendanceOvertime,
  rejectAttendanceOvertime,
  recoverOpenAttendance,
  getOwnAttendance,
  getTeamAttendance,
} from "../api/attendanceApi";

export function useOwnAttendance(enabled = true) {
  return useQuery({
    queryKey: ["attendance", "mine"],
    queryFn: getOwnAttendance,
    enabled,
  });
}

export function useTeamAttendance(enabled = true) {
  return useQuery({
    queryKey: ["attendance", "team"],
    queryFn: getTeamAttendance,
    enabled,
  });
}

function useAttendanceMutation(mutationFn) {
  const queryClient = useQueryClient();

  return useMutation({
    mutationFn,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["attendance"] });
      queryClient.invalidateQueries({ queryKey: ["dashboard"] });
    },
  });
}

export function useCheckIn() {
  return useAttendanceMutation(checkInCurrentEmployee);
}

export function useCheckOut() {
  return useAttendanceMutation(checkOutCurrentEmployee);
}

export function useStartBreak() {
  return useAttendanceMutation(startCurrentEmployeeBreak);
}

export function useEndBreak() {
  return useAttendanceMutation(endCurrentEmployeeBreak);
}

export function useApproveOvertime() {
  return useAttendanceMutation(approveAttendanceOvertime);
}

export function useRejectOvertime() {
  return useAttendanceMutation(rejectAttendanceOvertime);
}

export function useRecoverAttendance() {
  return useAttendanceMutation(({ attendanceId, recovery }) =>
    recoverOpenAttendance(attendanceId, recovery)
  );
}
