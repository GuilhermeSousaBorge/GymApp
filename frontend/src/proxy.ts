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

    if(token && pathname === "/login"){
        const url = new URL("/", request.url);
        return NextResponse.redirect(url);
    }

    if(token && isPublicUrl){
        const url = new URL("/", request.url);
        url.searchParams.set("next", pathname + request.nextUrl.search);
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