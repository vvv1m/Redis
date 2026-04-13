assume cs:code

; 74LS244输入端口地址
PORT_244 equ 04A0h
; 74LS273输出端口地址
PORT_273 equ 04B0h

code segment public
           org 100h

    start:
    l1:
           ; 从74LS244读取8位开关状态到AL
           mov dx, PORT_244
           in  al, dx
           xor al, 0Fh

           ; 将结果送到74LS273, 驱动LED显示
           mov dx, PORT_273
           out dx, al

           ; 循环执行, 实时刷新输入/输出状态
           jmp l1

code ends
end start 