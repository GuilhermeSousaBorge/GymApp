import { api } from "@/lib/api/client"
import type { LoginFormData } from './schemas';



export const login = (data: LoginFormData) => {
    return api("/api/auth/login", {
        method: "POST",
        body: data
    })
}