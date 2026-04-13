; code segment
;            assume cs:code
;            org    100h
;     start: 
;            ; 1. 写入控制字
;            mov    dx,04a6h
;            mov    al,70h      ; 通道1控制字: 70H (01110000B)
;            out    dx,al

;            ; 2. 写入计数初值 (设定为 5 次脉冲)
;            mov    dx,04a2h    ; 通道1数据端口
;            mov    al,05h
;            out    dx,al       ; 写入低字节 LSB = 05H
;            mov    al,00h
;            out    dx,al       ; 写入高字节 MSB = 00H，综合初值为 0005H

;            ; 3. 驻留程序，等待外部脉冲
;            jmp    $
; code ends
;                            end      start

code segment
           assume cs:code
           org    100h
    start: 
           ; 1. 将通道 0 配置为慢速时钟源 (分频器)
           mov    dx,04a6h
           mov    al,36h      ; 通道0，先低后高，方式3方波 (36H)
           out    dx,al

           mov    dx,04a0h    ; 通道0数据端口
           mov    al,50h      ; 初值低字节 LSB = 50H
           out    dx,al       
           mov    al,0c3h     ; 初值高字节 MSB = C3H (综合为 C350H = 50000)
           out    dx,al       

           ; 2. 将通道 1 配置为工作方式 0
           mov    dx,04a6h
           mov    al,70h      ; 通道1，先低后高，方式0计数结束变高 (70H) 0111 0000
           out    dx,al

           mov    dx,04a2h    ; 通道1数据端口
           mov    al,64h      ; 初值低字节 LSB = 64H 
           out    dx,al       
           mov    al,00h      ; 初值高字节 MSB = 00H (综合为 0064H = 100)
           out    dx,al       

           ; 3. 驻留程序，等待自动计数
           jmp    $
code ends
                           end      start