import { ReactNode } from "react"


type Props = {
    title: string,
    children?: ReactNode
}

export default function PageHeader({ title, children }: Props) {
    return(
        <div className="flex flex-wrap items-center justify-between gap-4">
            <h1 className="font-heading text-4xl font-bold">{title}</h1>
            {children}
        </div>
    )
}