; Ports: PA=04A0H, PB=04A2H, PC=04A4H, CTRL=04A6H

CODE SEGMENT
               ASSUME CS:CODE

    START:
               MOV    DX, 04A6H
               ; 90H -- 1 00 1 0 0 0 0
               MOV    AL, 90H
               ;MOV     AL, 
               OUT    DX, AL

    l1:
               MOV    DX, 04A0H
               IN     AL, DX
               MOV    DX, 04A2H
               OUT    DX, AL
               JMP    l1

CODE ENDS
END START
