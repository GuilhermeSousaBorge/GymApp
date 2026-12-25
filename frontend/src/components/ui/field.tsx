import { type ComponentProps, ReactNode, useId } from "react";
import { Textarea } from "./textarea";
import { NativeSelect } from "./native-select";


type FieldProps = ComponentProps<"input"> & {
    label: string;
    error?: string;
}

type Common = {
    label: string
    error?: string
}

function FieldFrame({id, name, label, error, children} : Common & {id: string; name?: string; children: ReactNode}){
    return(
        <div className="flex flex-col gap-1.5">
            <label htmlFor={id} className="text-sm font-medium">{label}</label>
            {children}
            {error && 
                <p id={`${id}-error`} data-field-error={name} className="text-sm text-destructive">{error}</p>
            }
        </div>
    )
}

export function TextareaField({ label, error, ...props} : Common & ComponentProps<"textarea">){
    const id = useId();
    return(
        <FieldFrame id={id} name={props.name} label={label} error={error}>
            <Textarea 
                id={id}
                aria-invalid={!!error}
                aria-describedby={error ? `${id}-error` : undefined}
                {...props}
            />
        </FieldFrame>
    )
}

export function Field({ label, error, ...props }: FieldProps) {

    const id = useId();
    const errorId = `${id}-error`;

    return (
        <FieldFrame id={id} name={props.name} label={label} error={error}>
            <input 
                id={id}
                aria-invalid={!!error} 
                aria-describedby={error ? errorId : undefined} 
                className="h-11 w-full rounded-lg border border-input bg-background px-3 text-base outline-none focus-visible:ring-2 focus-visible:ring-ring aria-invalid:border-destructive"
                {...props}
            />
        </FieldFrame>
    )
}

export function SelectField({label, error, ...props} : Common & ComponentProps<typeof NativeSelect>){

    const id = useId();

    return(
        <FieldFrame id={id} name={props.name} label={label} error={error}>
            <NativeSelect
                id={id}
                aria-invalid={!!error}
                aria-describedby={error ? `${id}-error` : undefined}
                className="w-full"
                {...props}
            />
        </FieldFrame>
    )
}


