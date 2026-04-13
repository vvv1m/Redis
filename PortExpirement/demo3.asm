code segment
           assume cs:code
           org    100h
    start: mov    dx,04a6h
           mov    al,36h      ;通道0
           out    dx,al

           mov    dx,04a0h
           mov    al,00h
           out    dx,al
           mov    al,40h
           out    dx,al

           mov    dx,04a6h
           mov    al,76h      ;通道1
           out    dx,al

           mov    dx,04a2h
           mov    al,02h
           out    dx,al
           mov    al,0h
           out    dx,al

           mov    dx,04a6h
           mov    al,0b6h     ;通道2
           out    dx,al
           
           mov    dx,04a4h
           mov    al,2h
           out    dx,al
           mov    al,00h
           out    dx,al
           jmp    $
code ends
                           end      start