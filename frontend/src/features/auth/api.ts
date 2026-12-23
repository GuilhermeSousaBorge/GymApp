import { api } from "@/lib/api/client"
import type { LoginFormData } from './schemas';
import type { Me } from "./types";



export const login = (data: LoginFormData) => {
    return api("/api/auth/login", {
        method: "POST",
        body: data
    })
}

export const logout = () => {
    return api("/api/auth/logout", {
        method: "POST"
    })
}

export const getMe = () => {
    return api<Me>("/api/me",{
        method: "GET"
    })
}

export const setPassword = (data: { token: string; password: string }) => {
    return api<void>("/api/auth/password/set", { method: "POST", body: data })
}

export const forgotPassword = (data: { email: string }) => {
    return api<void>("/api/auth/password/forgot", { method: "POST", body: data })
}
