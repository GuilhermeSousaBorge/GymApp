import { NextResponse, type NextRequest } from "next/server";


export const proxy = (request: NextRequest) => {

    const {pathname} = request.nextUrl;
    const token = request.cookies.get("access_token")?.value;

    const publicUrls = [
        "/login",
        "/definir-senha",
        "/esqueci-senha",
    ]

    const isPublicUrl = publicUrls.some(url => request.nextUrl.pathname.startsWith(url));

    // Só o /login manda quem já está logado para a home. O link do e-mail
    // (/definir-senha?token=...) precisa abrir mesmo com outra sessão no navegador.
    if(token && pathname === "/login"){
        const url = new URL("/", request.url);
        return NextResponse.redirect(url);
    }

    if(isPublicUrl){
        return NextResponse.next();
    }

    if(!token){
        const url = new URL("/login", request.url);
        url.searchParams.set("next", pathname + request.nextUrl.search);
        return NextResponse.redirect(url);
    }



     return NextResponse.next();

};

export const config = {
    matcher: ["/((?!api|_next/static|_next/image|favicon.ico).*)"],
};