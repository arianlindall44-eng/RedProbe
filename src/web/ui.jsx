// Adapted from shadcn/ui New York v4 switch and dialog. See shadcn.LICENSE
import React from 'react'
import * as SwitchPrimitive from '@radix-ui/react-switch'
import * as DialogPrimitive from '@radix-ui/react-dialog'
import {X} from 'lucide-react'
export function Switch(props){
 return <SwitchPrimitive.Root data-slot="switch" {...props}><SwitchPrimitive.Thumb data-slot="switch-thumb"/></SwitchPrimitive.Root>
}
export function Dialog(props){return <DialogPrimitive.Root data-slot="dialog" {...props}/>}
export function Sheet({title,children,close}){
 return <Dialog open onOpenChange={open=>!open&&close()}><DialogPrimitive.Portal>
 <DialogPrimitive.Overlay className="shade"/><DialogPrimitive.Content aria-describedby={undefined} className="sheet">
 <header><DialogPrimitive.Title>{title}</DialogPrimitive.Title><DialogPrimitive.Close aria-label="关闭"><X/></DialogPrimitive.Close></header>
 {children}</DialogPrimitive.Content></DialogPrimitive.Portal></Dialog>
}
