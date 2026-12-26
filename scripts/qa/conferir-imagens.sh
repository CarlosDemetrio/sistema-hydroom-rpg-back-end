# Confere o depósito de imagens de dentro do container: lê, grava, relê e apaga um arquivo de teste. Não mostra segredo.
# Uso: ssh <servidor> 'docker exec -i <container> sh -s' < scripts/qa/conferir-imagens.sh
cat > /tmp/r2t.pl <<'P'
use strict; use POSIX qw(strftime);
my @K=(1116352408,1899447441,3049323471,3921009573,961987163,1508970993,2453635748,2870763221,3624381080,310598401,607225278,1426881987,1925078388,2162078206,2614888103,3248222580,3835390401,4022224774,264347078,604807628,770255983,1249150122,1555081692,1996064986,2554220882,2821834349,2952996808,3210313671,3336571891,3584528711,113926993,338241895,666307205,773529912,1294757372,1396182291,1695183700,1986661051,2177026350,2456956037,2730485921,2820302411,3259730800,3345764771,3516065817,3600352804,4094571909,275423344,430227734,506948616,659060556,883997877,958139571,1322822218,1537002063,1747873779,1955562222,2024104815,2227730452,2361852424,2428436474,2756734187,3204031479,3329325298); my @H0=(1779033703,3144134277,1013904242,2773480762,1359893119,2600822924,528734635,1541459225);
sub sha256{my $m=shift;my $l=length($m)*8;$m.="\x80";$m.="\0" while length($m)%64!=56;$m.=pack('NN',0,$l);my @H=@H0;my $M=0xffffffff;
 my $rr=sub{(($_[0]>>$_[1])|($_[0]<<(32-$_[1])))&$M};
 for my $o(0..length($m)/64-1){my @w=unpack('N16',substr($m,$o*64,64));
  for my $i(16..63){my $a=$w[$i-15];my $b=$w[$i-2];$w[$i]=($w[$i-16]+($rr->($a,7)^$rr->($a,18)^($a>>3))+$w[$i-7]+($rr->($b,17)^$rr->($b,19)^($b>>10)))&$M}
  my($a,$b,$c,$d,$e,$f,$g,$h)=@H;
  for my $i(0..63){my $t1=($h+($rr->($e,6)^$rr->($e,11)^$rr->($e,25))+(($e&$f)^((~$e&$M)&$g))+$K[$i]+$w[$i])&$M;
   my $t2=(($rr->($a,2)^$rr->($a,13)^$rr->($a,22))+(($a&$b)^($a&$c)^($b&$c)))&$M;($h,$g,$f,$e,$d,$c,$b,$a)=($g,$f,$e,($d+$t1)&$M,$c,$b,$a,($t1+$t2)&$M)}
  my @n=($a,$b,$c,$d,$e,$f,$g,$h);$H[$_]=($H[$_]+$n[$_])&$M for 0..7}
 pack('N8',@H)}
sub sha256_hex{unpack('H*',sha256($_[0]))}
sub hmac_sha256{my($m,$k)=@_;$k=sha256($k) if length($k)>64;$k.="\0"x(64-length $k);sha256(($k^("\x5c"x64)).sha256(($k^("\x36"x64)).$m))}
sub hmac_sha256_hex{unpack('H*',hmac_sha256(@_))}
die "conta errada" unless sha256_hex('abc') eq 'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad';
die "hmac errado" unless hmac_sha256_hex('what do ya want for nothing?','Jefe') eq '5bdcc146bf60754e6a042426089575c75a003f089d2739839dec58b964ec3843';
my ($falsa,$M,$arq)=@ARGV; my $corpo=$M eq 'PUT'?'teste':''; my $h=$ENV{R2_ENDPOINT}; $h=~s#^https://##; $h=~s#/$##;
my $b=$ENV{R2_IMAGENS_BUCKET}; my ($k,$s)=($ENV{R2_IMAGENS_CHAVE},$ENV{R2_IMAGENS_SEGREDO});
$k='0123456789abcdef'x2 if $falsa eq 'chave'; $s='0123456789abcdef'x4 if $falsa eq 'segredo';
my @t=gmtime; my $d=strftime('%Y%m%d',@t); my $a=strftime('%Y%m%dT%H%M%SZ',@t); my $v=sha256_hex($corpo);
my $qs=$arq?'':'list-type=2&max-keys=1'; my $cam=$arq?"/$b/$arq":"/$b"; my $u=$qs?"$cam?$qs":$cam; my $n=length $corpo;
my $c="$M\n$cam\n$qs\nhost:$h\nx-amz-content-sha256:$v\nx-amz-date:$a\n\nhost;x-amz-content-sha256;x-amz-date\n$v";
my $e="$d/auto/s3/aws4_request"; my $st="AWS4-HMAC-SHA256\n$a\n$e\n".sha256_hex($c);
my $z=hmac_sha256('aws4_request',hmac_sha256('s3',hmac_sha256('auto',hmac_sha256($d,"AWS4$s"))));
my $g=hmac_sha256_hex($st,$z);
print "$M $u HTTP/1.1\r\nHost: $h\r\nx-amz-content-sha256: $v\r\nx-amz-date: $a\r\nAuthorization: AWS4-HMAC-SHA256 Credential=$k/$e, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=$g\r\nContent-Length: $n\r\nConnection: close\r\n\r\n$corpo";
P
H=$(printf '%s' "$R2_ENDPOINT" | sed 's#^https://##; s#/$##')
A=rpg-fichas/teste-de-chave.txt
for f in "GET" "PUT $A" "GET $A" "DELETE $A" "GET $A"; do
  r=$(perl /tmp/r2t.pl nada $f 2>/tmp/r2e | openssl s_client -quiet -ign_eof -connect "$H:443" -servername "$H" 2>/dev/null)
  echo "[$f] $(printf '%s' "$r" | head -1 | tr -d '\r') $(printf '%s' "$r" | grep -oE '<(Code|Message)>[^<]*|<KeyCount>[0-9]+' | tr '\n' ' ')"
done
sed 's/[0-9a-f]\{32,\}/<oculto>/g' /tmp/r2e | head -2; rm -f /tmp/r2t.pl /tmp/r2e
