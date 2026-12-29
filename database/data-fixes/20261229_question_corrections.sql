-- 2026-12-29 题库校对修正（AI 辅助初校，待本人复核）；执行前请备份数据库。
SET NAMES utf8mb4;
START TRANSACTION;
UPDATE questions SET ques_answer = 'D', ques_analysis = 'C++ 程序由函数构成，函数是程序的基本单位，main 函数只是程序的入口；语句是函数体内执行操作的单位，不能与“程序的基本单位”混为一谈。' WHERE ques_id = 3;
UPDATE questions SET ques_analysis = '注释在翻译阶段被替换为一个空格，不参与后续编译，也不会出现在目标程序中。' WHERE ques_id = 5;
UPDATE questions SET ques_options = 'A. main函数必须出现在所有函数之前 B. main函数可以出现在源文件中其他函数之前或之后 C. main函数必须出现在所有函数之后 D. main函数必须出现在固定位置' WHERE ques_id = 6;
UPDATE questions SET ques_options = 'A. ch="A"; B. ch=''\\x''; C. ch=''\\q''; D. ch=''\\\\'';', ques_analysis = 'D 中 ''\\\\'' 是合法转义字符，表示一个反斜杠。A 把字符串字面量赋给 char，类型不匹配；B 的十六进制转义 \\x 后缺少十六进制数字；C 的 \\q 不是合法转义序列。' WHERE ques_id = 8;
UPDATE questions SET ques_content = '字符串 "\\''\\t\\n\\\\\\045" 的长度为（ ）。', ques_analysis = '\\''、\\t、\\n、\\\\、\\045 各表示一个字符，共 5 个字符；其中 \\045 是八进制转义（ASCII 37，即 %）。' WHERE ques_id = 9;
UPDATE questions SET ques_options = 'A. 10<x<20 B. x>10||x<20 C. x>10&x>20 D. !(x<=10||x>=20)', ques_answer = 'D', ques_analysis = 'A 中 10<x<20 按从左到右结合，不能表示区间；B 用逻辑或连接，任一条件成立即可，范围过大；C 要求 x>10 且 x>20，实际只覆盖 x>20；D 由德摩根律等价于 x>10 && x<20，选 D。' WHERE ques_id = 13;
UPDATE questions SET ques_options = 'A. b=a/2 B. b=6-(--a) C. b=a%2 D. b=a>3?2:1' WHERE ques_id = 15;
UPDATE questions SET ques_options = 'A. if(x && y) i++; B. if(x == y) i++; C. if(x | y) i++; D. if(!x) i++;' WHERE ques_id = 18;
UPDATE questions SET ques_options = 'A. int a(10); B. int n=10,a[n]; C. int n; int a[n]; D. #define SIZE 10
int a[SIZE];', ques_analysis = '一维数组的长度在标准 C++ 中必须是编译期常量。D 先用宏定义 SIZE 为 10，再另起一行声明 int a[SIZE]，预处理后等价于 int a[10];，因此正确。A 不是数组定义；B、C 用运行期变量 n 定义数组，属于 C99 变长数组，标准 C++ 不支持。' WHERE ques_id = 28;
UPDATE questions SET ques_options = 'A. 指针中存放的是地址值 B. 指针的类型就是它所指向数据的类型 C. 指针是变量 D. 指针的值是可以改变的' WHERE ques_id = 30;
UPDATE questions SET ques_content = '在一个链队中，假设f和r分别为队首和队尾指针，删除一个结点的运算是（ ）。', ques_options = 'A、r = f->next B、r = r->next C、f = f->next D、f = r->next' WHERE ques_id = 40;
UPDATE questions SET ques_analysis = '从4092个数据中只取最小的10个时，可在选项内优先考虑堆式Top-K：维护大小为10的大顶堆，扫描数据并淘汰堆顶较大者，只需取满10个，不必把4092个数据全部排完。严格说，堆排序通常要排完所有元素；本题若允许在取满10个后提前结束，B比全表快排和直接选择更合适。' WHERE ques_id = 47;
UPDATE questions SET ques_analysis = 'M按行存储时，M[3][5]前有3×6+5=23个元素。按列存储M[x][y]时，其前面有y个完整列（每列5个元素）再加本列前x个元素，偏移为5y+x。令5y+x=23，得y=4、x=3，即M[3][4]，选B。每个元素占4个字符，但比较起始地址时等式两边同乘4，不影响结果。' WHERE ques_id = 55;
UPDATE questions SET ques_content = '对于一个有向图，其邻接矩阵表示比邻接表表示更易于（ ）。', ques_options = 'A、求一个顶点的入度 B、求一个顶点的出邻接点 C、进行图的深度优先遍历 D、进行图的广度优先遍历' WHERE ques_id = 59;
UPDATE questions SET ques_analysis = '折半（二分）查找要求线性表采用顺序存储，且关键字必须有序（递增或递减，可以有相等元素）。查找时每次将待查区间缩小一半。' WHERE ques_id = 61;
UPDATE questions SET ques_analysis = '按层序编号检查完全二叉树（下标从1开始）：D中编号3的结点40，其孩子是编号6的60和编号7的66，40小于孩子，不满足大顶堆“父结点不小于孩子”的条件；同时根结点100也说明它不是小顶堆。因此D不是堆，A、B、C分别满足大顶堆或小顶堆条件。' WHERE ques_id = 62;
UPDATE questions SET ques_answer = 'B', ques_analysis = '长度为n的串，非空子串有n(n+1)/2个；按教材通用口径，空串也是任意串的子串，所以子串总数为n(n+1)/2+1。n=8时为8×9/2+1=37，选B。若问“真子串”，才需从37个中扣除原串本身，得36。' WHERE ques_id = 63;
UPDATE questions SET ques_analysis = '进栈顺序为1,2,3,4。若4先出栈，说明1,2,3均已入栈，之后出栈顺序应为3,2,1。C要求先出4、再出3后出1，但出栈4、3后栈顶是2，下一个只能出2，因此C不可能；A、B、D均可通过合理的入栈和出栈操作实现。' WHERE ques_id = 65;
UPDATE questions SET ques_content = '对顺序存储的线性表，设其长度为n。插入位置共n+1个且等概率，插入一个元素时平均要移动表中的（ ）个元素。', ques_analysis = 'n+1个插入位置对应的移动次数为n,n-1,…,0，总移动次数为n(n+1)/2，除以n+1得n/2，选A。' WHERE ques_id = 66;
UPDATE questions SET ques_content = '设连通图G中的边集E={(a,b),(a,e),(a,c),(b,e),(e,d),(d,f),(f,c)}。从顶点a出发，且邻接点按字母序优先访问，则深度优先遍历序列为（ ）。', ques_analysis = '按邻接点字母序优先的DFS：a先访问b，b访e，e访d，d访f，f访c；其余邻接点均已访问，得到abedfc，选A。B在f后应先访问尚未访问的d，故不成立；C、D也不符合该邻接点次序。' WHERE ques_id = 74;
UPDATE questions SET ques_analysis = '按严蔚敏教材常用的“挖坑填数”划分法，以第一个记录45为基准，一趟划分后为42,40,45,55,80,85，选C。不同分区实现可能得到不同的中间排列，但两侧元素应分别不大于和不小于基准。' WHERE ques_id = 76;
UPDATE questions SET ques_content = '设环形队列中数组的下标为0～N-1，其队头、队尾指针分别为front和rear（front指向当前队首元素，rear指向下一个入队位置），则其元素个数为（ ）。', ques_analysis = '在front指向队首元素、rear指向下一个入队位置的约定下，队列元素个数为(rear-front+N)%N，选D。' WHERE ques_id = 82;
UPDATE questions SET ques_content = '下列关于 C++ 引用的说法中，正确的是（ ）。', ques_options = 'A. 引用必须在定义时初始化 B. 引用可以先不初始化，之后再绑定对象 C. 引用可以重新绑定到另一个对象 D. 引用是一个独立对象，可以通过取地址得到引用自身的地址', ques_answer = 'A', ques_analysis = '引用不是独立对象，而是已有对象的别名；定义引用时必须初始化，并且之后不能重新绑定。对引用使用取地址运算符得到的是被引用对象的地址，因此选 A。', ques_kp = '基础语法与数据类型', ques_score = '1500' WHERE ques_id = 114;
UPDATE questions SET ques_content = '在关系数据库中，外键的主要作用是（ ）。', ques_options = 'A. 唯一标识本表中的每一个元组 B. 保证被参照表中属性的取值互不相同 C. 建立两个关系之间的参照完整性约束 D. 提高对表进行全表扫描的速度', ques_answer = 'C', ques_analysis = '外键是一个关系中的属性（组），其取值参照另一个关系的主键或候选键，用于建立表间联系并保证参照完整性；唯一标识元组是主键或候选键的作用。', ques_kp = '关系型数据库', ques_score = '1500' WHERE ques_id = 115;
COMMIT;
