import { useLogout } from "@/features/auth/hooks";
import { menuFor } from "@/features/auth/menu";
import type { Me } from "@/features/auth/types"
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Button } from "../ui/button";


type Props = {
    me: Me,
    onNavigate?: () => void
}

const isCurrent = (pathname: string, href: string) : boolean => {
    if(pathname === href) return true;
    if(href === "/") return false;
    if(pathname.startsWith(href + "/")) return true;
    return false;
}

export default function SidebarContent({ me, onNavigate }: Props) {

    const pathname = usePathname();
    const logout = useLogout()

    return(
        <div className="flex flex-col h-full gap-6 p-6">
            <p className="px-3.5 font-heading text-3xl font-bold">GYMAPP</p>
            <nav className="flex flex-col gap-1">
                {menuFor(me.role).map((item) => (
                    <Link 
                        key={item.href}
                        href={item.href}
                        onClick={onNavigate}
                        aria-current={isCurrent(pathname, item.href) ? "page" : undefined}
                        className="flex min-h-11 items-center rounded-lg px-3.5 hover:bg-foreground/5 aria-[current=page]:bg-primary aria-[current=page]:font-semibold"
                    >
                        {item.label}
                    </Link>
                ))}
            </nav>
            <div className="mt-auto flex items-center justify-between gap-2 border-t pt-4 pl-3.5">
                <span className="truncate text-sm font-medium">{me.name}</span>
                <Button type="button" variant="ghost" onClick={() => logout.mutate()}>
                    Sair
                </Button>
            </div>
        </div>
    )
}