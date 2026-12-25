import { ReactNode } from "react"

type Props = {
    variant:  "error" | "success" | "empty"
    role?: "alert" | "status"
    children?: ReactNode
}

const STYLE = {
    success: "bg-success/5 text-success",
    error: "bg-destructive/5 text-destructive",
    empty: "text-center text-muted-foreground"
}

export default function Message({variant, role, children} : Props){

    return(
        <p className={`rounded-lg px-3.5 py-3 text-sm ${STYLE[variant]}`} role={role}>{children}</p>
    )
}