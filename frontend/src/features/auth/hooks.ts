"use client";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getMe, logout } from "./api";
import { useRouter } from 'next/navigation';



export const useMe = () => {
    return useQuery({
        queryKey: ["me"],
        queryFn: getMe,
        retry: false,
    });
}


export const useLogout = () => {
    
    const queryClient = useQueryClient();
    const router = useRouter();

    return useMutation({
        mutationFn: logout,
        onSettled: () => {
            queryClient.clear();
            router.replace("/login");
        }
    });
};