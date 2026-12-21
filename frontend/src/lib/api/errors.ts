export type FieldError = {
    field: string;
    message: string;
}

type ProblemDetails = {
    status?: number;
    code?: string;
    detail?: string;
    title?: string;
    errors?: FieldError[];
}


export class ApiError extends Error {
    readonly status: number;
    readonly code: string;
    readonly errors: FieldError[];
  constructor(message = "Ocorreu um erro na requisição", status: number, code = "UNKNOWN", errors: FieldError[] = []) {
    super(message);
    this.status = status;
    this.code = code;
    this.errors = errors;
    this.name = "ApiError";
  }


  static async from(response: Response): Promise<ApiError> {
        try{
            const problem = (await response.json()) as ProblemDetails;
            const status = response.status;
            const code = problem.code ?? "UNKNOWN";
            const message = problem.detail ?? problem.title ?? "Ocorreu um erro na requisição";
            const errors = problem.errors ?? [];
            return new ApiError(message, status, code, errors);
        }catch{
            return new ApiError(
                "Ocorreu um erro na requisição",
                response.status,
                "UNKNOWN",
                [],
            );
        }
    }
}
